package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.data.CreativeProject
import com.example.data.EffectPreset
import com.example.data.STUDIO_TEMPLATES
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAccentText
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyanBright
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * AI Lab Tab matching Screenshot 7: Highlight recap filmstrip + Quick action pills +
 * Real Assistant chat (when Firebase AI is ready) or honest offline AI setup card.
 */
@Composable
fun AiLabTab(
    isFirebaseReady: Boolean,
    language: AppLanguage,
    messagesState: StreamUiState<List<com.example.data.AssistantMessage>>,
    streamingReply: String?,
    isBusy: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onClearError: () -> Unit,
    onShowMessage: (String) -> Unit,
    onQuickPhotoEdit: () -> Unit,
    onQuickAutoCut: () -> Unit,
    onOpenCloudSetup: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (isFirebaseReady) {
            // Quick pills row above the live Gemini Nova AI Assistant
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Recap your highlights",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        AiLabPill("Quick photo edit", Icons.Rounded.Image, onQuickPhotoEdit)
                    }
                    item {
                        AiLabPill("AutoCut", Icons.Rounded.ContentCut, onQuickAutoCut)
                    }
                    item {
                        AiLabPill("Viral Hook Ideas", Icons.Rounded.AutoAwesome) {
                            onSendMessage("Give me 5 viral hook ideas for a 12-second beat-sync reel")
                        }
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                AssistantScreen(
                    language = language,
                    messagesState = messagesState,
                    streamingReply = streamingReply,
                    isBusy = isBusy,
                    errorMessage = errorMessage,
                    onSendMessage = onSendMessage,
                    onClearChat = onClearChat,
                    onClearError = onClearError,
                    onShowMessage = onShowMessage
                )
            }
        } else {
            // Honest Offline AI Lab view matching screenshot 7's clean layout
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI Lab",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Surface(
                            shape = CircleShape,
                            color = StudioSurfaceHigh
                        ) {
                            Text(
                                text = "Local mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                item {
                    Text(
                        text = "Create viral highlights",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                }
                // Filmstrip collage card using real bundled template art
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioOutlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onQuickAutoCut)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                STUDIO_TEMPLATES.take(4).forEach { tpl ->
                                    AsyncImage(
                                        model = tpl.imageRes,
                                        contentDescription = tpl.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.62f)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Remix trending templates",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                            }
                        }
                    }
                }
                // Quick Action Pills matching Screenshot 7
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AiLabPill("Quick photo edit", Icons.Rounded.Image, onQuickPhotoEdit)
                        AiLabPill("AutoCut Beat Edit", Icons.Rounded.ContentCut, onQuickAutoCut)
                        AiLabPill("Enable Cloud AI (Gemini)", Icons.Rounded.AutoAwesome, onOpenCloudSetup)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiLabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
    }
}

/**
 * Projects Tab matching Screenshot 1:
 * Projects header, Local/Cloud/Media tabs, filter chips, Space banner, empty state +
 * floating cyan "+ Create" button.
 */
@Composable
fun ProjectsTab(
    projectsState: StreamUiState<List<CreativeProject>>,
    isFirebaseReady: Boolean,
    onCreateNew: () -> Unit,
    onOpenProject: (CreativeProject) -> Unit,
    onOpenCloudSetup: () -> Unit,
) {
    var selectedSection by remember { mutableStateOf("Local") }
    var selectedFilter by remember { mutableStateOf("All") }

    val sections = listOf("Local", "Cloud", "Exported")
    val filters = listOf("All", "Video", "Photo")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Projects",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
            }

            // Section Underline Tabs: Local | Cloud | Exported
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    sections.forEach { sec ->
                        val active = selectedSection == sec
                        Column(
                            modifier = Modifier
                                .clickable { selectedSection = sec }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = sec,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) TextPrimary else TextMuted
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(2.5.dp)
                                    .background(if (active) TextPrimary else Color.Transparent)
                            )
                        }
                    }
                }
            }

            // Filter Pills: All | Video | Photo
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    filters.forEach { f ->
                        val active = selectedFilter == f
                        FilterChip(
                            selected = active,
                            onClick = { selectedFilter = f },
                            label = { Text(f) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = TextPrimary,
                                containerColor = StudioSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = StudioOutlineSubtle,
                                selectedBorderColor = TextPrimary,
                                selectedBorderWidth = 1.5.dp
                            )
                        )
                    }
                }
            }

            // Space / Cloud Sync Banner Card
            item {
                Surface(
                    onClick = if (isFirebaseReady) onCreateNew else onOpenCloudSetup,
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE7F9FB)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFirebaseReady) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = ElectricCoral,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ReelNova Space", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(
                                text = if (isFirebaseReady) "Cloud sync active across devices" else "Tap to set up cloud sync & AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
                    }
                }
            }

            when (projectsState) {
                is StreamUiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ElectricCoral)
                        }
                    }
                }
                is StreamUiState.Error -> {
                    item {
                        Text(projectsState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is StreamUiState.Success -> {
                    val items = projectsState.data.filter { p ->
                        val mediaOk = when (selectedFilter) {
                            "Video" -> p.mediaType == "VIDEO"
                            "Photo" -> p.mediaType == "PHOTO"
                            else -> true
                        }
                        val secOk = when (selectedSection) {
                            "Exported" -> p.status == "EXPORTED" || p.status == "SHARED"
                            else -> true
                        }
                        mediaOk && secOk
                    }
                    if (items.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 44.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Inbox, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                                Text("No projects yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Your projects will appear here.\nStart creating now.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = onCreateNew,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp).testTag("projects_empty_create_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Create", color = TextPrimary)
                                }
                            }
                        }
                    } else {
                        items(items, key = { it.id }) { proj ->
                            val preset = EffectPreset.fromId(proj.effectPreset)
                            Surface(
                                onClick = { onOpenProject(proj) },
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioOutlineSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(preset.swatchColor.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (proj.mediaType == "VIDEO") Icons.Rounded.PlayArrow else Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = TextPrimary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${preset.label} • ${proj.exportQuality} • ${proj.status}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Text("${proj.viewsCount}v", style = MaterialTheme.typography.labelSmall, color = CyberMint, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Signature Floating Cyan "+ Create" Pill (Screenshot 1)
        FloatingActionButton(
            onClick = onCreateNew,
            shape = CircleShape,
            containerColor = StudioCyanBright,
            contentColor = OnAccentText,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("projects_fab_create")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create new edit", tint = Color.White)
                Text("Create", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Me / Profile Tab matching Screenshot 2:
 * Avatar + Sign in / Name, Cyan-gradient Creator Hub card, Language (EN/বাংলা/हिन्दी),
 * Export Quality (1080p/4K), Analytics link, and Settings / Sign out.
 */
@Composable
fun MeProfileTab(
    userName: String,
    userEmail: String?,
    isFirebaseReady: Boolean,
    language: AppLanguage,
    defaultQuality: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectQuality: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenCloudSetupOrSignOut: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StudioSurfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFirebaseReady) userName else "ReelNova Creator",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = userEmail ?: if (isFirebaseReady) "Signed in" else "Local Studio • All editing & MP4 export ready (Tap for Cloud setup)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onOpenCloudSetupOrSignOut) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextPrimary)
                }
            }
        }

        // Cyan-Blue Gradient Creator Hub Card (matching Screenshot 2)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFCFF7FC), Color(0xFFD6E9FF))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ReelNova Creator Studio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Button(
                                onClick = onOpenEditor,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TextPrimary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text("Open Editor", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Materials", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Motion FX", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Filters", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Retouch", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Language Selector (EN / বাংলা / हिन्दी)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text("${lang.nativeLabel} • ${lang.englishName}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioCyanBright.copy(alpha = 0.28f),
                                    selectedLabelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("me_lang_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        // Default Export Quality Selector (1080p / 4K)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Default Export Quality", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1080p", "4K").forEach { q ->
                            FilterChip(
                                selected = defaultQuality == q,
                                onClick = { onSelectQuality(q) },
                                label = { Text(q) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioCyanBright.copy(alpha = 0.28f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Action rows matching Screenshot 2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isFirebaseReady) {
                    ProfileActionRow("Analytics & Insights", Icons.Rounded.Insights, onOpenAnalytics)
                }
                ProfileActionRow(
                    label = if (isFirebaseReady) "Sign out" else "Cloud AI & Sync Setup",
                    icon = if (isFirebaseReady) Icons.AutoMirrored.Rounded.Logout else Icons.Rounded.CloudOff,
                    onClick = onOpenCloudSetupOrSignOut
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.app_icon_mark),
                        contentDescription = "ReelNova logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "You're a ReelNova creator!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Create beat-synced reels, photo grades & templates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
        }
    }
}
