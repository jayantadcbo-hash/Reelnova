package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FirebaseMissingScreen(
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onContinueOffline: (() -> Unit)? = null
) {
    val title = when (language) {
        AppLanguage.BENGALI -> "Firebase কনফিগারেশন পাওয়া যায়নি"
        AppLanguage.HINDI -> "Firebase कॉन्फ़िगरेशन नहीं मिला"
        AppLanguage.ENGLISH -> "Firebase Setup Required"
    }
    val subtitle = when (language) {
        AppLanguage.BENGALI -> "এই APK বিল্ডে google-services.json ফাইলটি না থাকায় Google Sign-In, Cloud Sync এবং AI চালু করা যায়নি।"
        AppLanguage.HINDI -> "इस APK बिल्ड में google-services.json फ़ाइल न होने से Google Sign-In, Cloud Sync और AI चालू नहीं हो सकते।"
        AppLanguage.ENGLISH -> "This APK was built without google-services.json, so Google Sign-In, Cloud Sync, and AI cannot initialize."
    }
    val stepTitle = when (language) {
        AppLanguage.BENGALI -> "কীভাবে ঠিক করবেন:"
        AppLanguage.HINDI -> "कैसे ठीक करें:"
        AppLanguage.ENGLISH -> "How to fix:"
    }
    val stepBody = when (language) {
        AppLanguage.BENGALI ->
            "1. সবচেয়ে সহজ উপায়: AI Studio-এর Settings মেনু থেকে সরাসরি APK ডাউনলোড করে ইনস্টল করুন (ওখানে Firebase আগে থেকেই সেট করা থাকে)।\n\n" +
                "2. GitHub Actions বিল্ডে Google Sign-In চালু করতে: GitHub Repo Settings → Secrets → Actions-এ GOOGLE_SERVICES_JSON (app/google-services.json) এবং DEBUG_KEYSTORE_BASE64 যোগ করুন, অথবা Release পেজে দেখানো SHA-1 Firebase Console-এ অ্যাড করুন।"
        AppLanguage.HINDI ->
            "1. सबसे आसान तरीका: AI Studio के Settings मेनू से सीधा APK डाउनलोड करके इंस्टॉल करें (वहाँ Firebase पहले से सेट होता है)।\n\n" +
                "2. GitHub Actions बिल्ड में Google Sign-In के लिए: Repo Settings → Secrets → Actions में GOOGLE_SERVICES_JSON और DEBUG_KEYSTORE_BASE64 जोड़ें, या Release पेज का SHA-1 Firebase Console में जोड़ें।"
        AppLanguage.ENGLISH ->
            "1. Easiest: Download the APK directly from AI Studio's Settings menu (Firebase & Google Sign-In are already bundled there).\n\n" +
                "2. For GitHub Actions CI builds: Add GOOGLE_SERVICES_JSON (app/google-services.json) and optionally DEBUG_KEYSTORE_BASE64 under Repo Settings → Secrets → Actions, or register the SHA-1 printed on the Release page in Firebase Console."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("firebase_missing_card")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = lang == language,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.nativeLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCoral.copy(alpha = 0.2f),
                                selectedLabelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("missing_lang_${lang.code}")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(ElectricCoral.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = title,
                        tint = ElectricCoral,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stepTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricCoral
                        )
                        Text(
                            text = stepBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (onContinueOffline != null) {
                    val backLabel = when (language) {
                        AppLanguage.BENGALI -> "ReelNova স্টুডিওতে ফিরে যান"
                        AppLanguage.HINDI -> "ReelNova स्टूडियो पर वापस जाएँ"
                        AppLanguage.ENGLISH -> "Back to ReelNova Studio"
                    }
                    Button(
                        onClick = onContinueOffline,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCoral,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("back_to_offline_studio_btn")
                    ) {
                        Text(backLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
