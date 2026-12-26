# ReelNova

AI-powered automatic video and photo editing studio for Android (Jetpack Compose + Material 3 + Firebase AI Logic + Cloud Firestore).

## One-Click APK Download

Once pushed to GitHub, GitHub Actions automatically compiles the Android APK and publishes it under **Releases → Latest**:

[![Download ReelNova APK](https://img.shields.io/badge/Download-ReelNova_APK-FF4D79?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest)

**Direct download steps:**
1. Open the **Releases** tab on the right side of this GitHub repository (or click the **Download ReelNova APK** badge above).
2. Tap **`ReelNova-latest.apk`** to download and install on Android.
3. To download the full source code instead, click **`<> Code` → `Download ZIP`**.

> **Note for Google Sign-In:** The CI-built APK uses a temporary GitHub Actions debug keystore. For Google Sign-In to work with Firebase Auth, register that keystore's SHA-1 in your Firebase console, or download the APK directly from AI Studio's Settings menu (which is signed with the already-registered key).

## Features
- **One-Tap AI Auto-Edit (Gemini):** Automatic color grading, custom effects, captions, trending hashtags, music mood match, and voiceover script generation.
- **Live Effects & HD Export:** Real-time ColorMatrix filters, brightness/contrast/saturation/vignette sliders, optional caption overlay, and gallery export.
- **Trending Music & Voiceover Studio:** Synthesized mood previews, local audio import, microphone voiceover recording with waveform visualizer, and multi-language TTS script reader.
- **One-Tap Social Sharing:** Direct sharing to Instagram, TikTok, Facebook, and YouTube with auto-copied caption and hashtags.
- **Nova AI Assistant:** Built-in streaming multi-turn creative assistant synced across devices.
- **Cloud Sync, Offline Ready & Analytics:** Google Sign-In with Firestore offline persistence, real-time creator metrics, and English / বাংলা / हिन्दी support.
