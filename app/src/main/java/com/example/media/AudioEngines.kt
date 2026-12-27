package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.core.AppLanguage
import com.example.data.TrendingTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "AudioEngines"

/**
 * Lightweight real AudioTrack ambient beat/chord previewer for trending tracks,
 * plus MediaPlayer playback for user-picked local audio files.
 */
class MusicPreviewPlayer(private val context: Context) {
    private var synthJob: Job? = null
    private var localPlayer: MediaPlayer? = null
    var activeTrackId: String? = null
        private set

    fun playTrack(track: TrendingTrack, scope: CoroutineScope) {
        stop()
        activeTrackId = track.id
        synthJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val beatSec = 60.0 / track.bpm.coerceIn(70, 150)
            val samplesPerBeat = (sampleRate * beatSec).toInt()
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samplesPerBeat * 2)

            val audioTrack = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                audioTrack.play()
                val pcm = ShortArray(samplesPerBeat)
                var beatIndex = 0
                while (isActive) {
                    val mult = track.chordMultipliers[beatIndex % track.chordMultipliers.size]
                    val freq = track.baseFreqHz * mult
                    val kickActive = beatIndex % 2 == 0
                    for (i in pcm.indices) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-t * 3.8)
                        val pad = 0.22 * sin(2.0 * PI * freq * t) +
                            0.12 * sin(2.0 * PI * (freq * 1.5) * t)
                        val kick = if (kickActive) {
                            val kf = 110.0 * exp(-t * 16.0) + 46.0
                            0.28 * sin(2.0 * PI * kf * t) * exp(-t * 11.0)
                        } else 0.0
                        val sample = ((pad * env + kick) * 16000.0).coerceIn(-32000.0, 32000.0)
                        pcm[i] = sample.toInt().toShort()
                    }
                    audioTrack.write(pcm, 0, pcm.size)
                    beatIndex++
                }
            } catch (e: Exception) {
                Log.w(TAG, "Synth preview ended: ${e.message}")
            } finally {
                runCatching {
                    audioTrack.stop()
                    audioTrack.release()
                }
            }
        }
    }

    fun playLocalAudio(uri: Uri) {
        stop()
        activeTrackId = "local"
        runCatching {
            localPlayer = MediaPlayer().apply {
                setDataSource(context, uri)
                isLooping = true
                prepare()
                start()
            }
        }.onFailure {
            Log.e(TAG, "Failed to play local audio URI", it)
            activeTrackId = null
        }
    }

    fun stop() {
        synthJob?.cancel()
        synthJob = null
        runCatching {
            localPlayer?.stop()
            localPlayer?.release()
        }
        localPlayer = null
        activeTrackId = null
    }
}

class VoiceoverRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var ampJob: Job? = null
    var recordedFile: File? = null
        private set

    fun startRecording(scope: CoroutineScope, onAmplitude: (Float) -> Unit): Result<Unit> {
        return runCatching {
            stopPlayback()
            val dir = File(context.cacheDir, "voiceovers").apply { mkdirs() }
            val outFile = File(dir, "voiceover_${System.currentTimeMillis()}.m4a")
            recordedFile = outFile

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr

            ampJob = scope.launch(Dispatchers.Main) {
                while (isActive && recorder != null) {
                    val amp = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
                    onAmplitude(amp.coerceIn(0.08f, 1f))
                    delay(80L)
                }
            }
        }.onFailure {
            Log.e(TAG, "Failed to start voiceover recording", it)
            stopRecording()
        }
    }

    fun stopRecording(): File? {
        ampJob?.cancel()
        ampJob = null
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        return recordedFile?.takeIf { it.exists() && it.length() > 0L }
    }

    fun playRecording(
        voiceFx: com.example.data.VoiceFxPreset = com.example.data.VoiceFxPreset.NORMAL,
        onCompleted: () -> Unit
    ): Boolean {
        val file = recordedFile ?: return false
        if (!file.exists()) return false
        stopPlayback()
        return runCatching {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { onCompleted() }
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && voiceFx != com.example.data.VoiceFxPreset.NORMAL) {
                    runCatching {
                        playbackParams = android.media.PlaybackParams()
                            .setPitch(voiceFx.pitch.coerceIn(0.5f, 2.0f))
                            .setSpeed(voiceFx.speed.coerceIn(0.5f, 2.0f))
                    }
                }
                start()
            }
            true
        }.getOrElse {
            Log.e(TAG, "Voiceover playback failed", it)
            false
        }
    }

    fun stopPlayback() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}

class ScriptTtsPlayer(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        voiceFx: com.example.data.VoiceFxPreset = com.example.data.VoiceFxPreset.NORMAL
    ) {
        if (!ready || text.isBlank()) return
        runCatching {
            tts?.language = language.locale
            tts?.setPitch(voiceFx.pitch.coerceIn(0.5f, 2.0f))
            tts?.setSpeechRate(voiceFx.speed.coerceIn(0.5f, 2.0f))
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reelnova_script")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
