package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.data.MotionEffect
import com.example.data.STUDIO_TEMPLATES
import com.example.data.StudioTemplate
import com.example.data.TEMPLATE_CATEGORIES
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.HeroBlueEnd
import com.example.ui.theme.HeroBlueMid
import com.example.ui.theme.HeroBlueStart
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAccentText
import com.example.ui.theme.StudioCyanBright
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private data class QuickToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null
)

/**
 * Edit Home Tab matching the crisp blue-gradient header, two large New video / Edit photo cards,
 * and 3-column quick-tools launcher grid. Every tile opens a real working ReelNova feature.
 */
@Composable
fun EditHomeTab(
    language: AppLanguage,
    onNewVideo: () -> Unit,
    onEditPhoto: () -> Unit,
    onOpenTool: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenAiLab: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val tools = remember(language) {
        listOf(
            QuickToolItem("autocut", "AutoCut", Icons.Rounded.ContentCut),
            QuickToolItem("retouch", "Retouch", Icons.Rounded.FaceRetouchingNatural),
            QuickToolItem("ai_gen", "AI Lab", Icons.Rounded.AutoAwesome),
            QuickToolItem("filters", "Photo tools", Icons.Rounded.Tune),
            QuickToolItem("story", "AI story", Icons.Rounded.AutoStories),
            QuickToolItem("voice", "Voiceover", Icons.Rounded.Mic),
            QuickToolItem("enhance", "Enhance HD", Icons.Rounded.HighQuality),
            QuickToolItem("captions", "Auto captions", Icons.Rounded.ClosedCaption),
            QuickToolItem("speed", "Adjust speed", Icons.Rounded.Speed),
            QuickToolItem("motion", "Motion FX", Icons.Rounded.AutoAwesomeMotion),
            QuickToolItem("audio", "Audio tools", Icons.Rounded.GraphicEq),
            QuickToolItem("templates", "Templates", Icons.Rounded.Layers, badge = "Hot"),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Blue Gradient Hero Section with ReelNova brand + New video / Edit photo cards
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to HeroBlueStart,
                            0.42f to HeroBlueMid,
                            0.74f to HeroBlueEnd,
                            1.0f to ObsidianBg
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Top brand + Search icon row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.app_icon_mark),
                                contentDescription = "ReelNova logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = "ReelNova",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Surface(
                            onClick = onOpenSearch,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_search_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search templates",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Title: Video create / Get started >
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Video create",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onNewVideo)
                        ) {
                            Text(
                                text = "Get started",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // Dual Primary Cards: + New video | Edit photo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = onNewVideo,
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1.18f)
                                .height(132.dp)
                                .testTag("home_new_video_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TextPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddBox,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "New video",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                        ) {
                            Surface(
                                onClick = onEditPhoto,
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFFEAF7FC),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("home_edit_photo_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Edit photo",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 4.dp),
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                            ) {
                                Text(
                                    text = "Free templates",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3-Column Quick Tools Grid
        item {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tools.chunked(3).forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTools.forEach { tool ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        when (tool.id) {
                                            "templates" -> onOpenTemplates()
                                            "ai_gen", "story" -> onOpenAiLab()
                                            else -> onOpenTool(tool.id)
                                        }
                                    }
                                    .padding(vertical = 14.dp, horizontal = 4.dp)
                                    .testTag("quick_tool_${tool.id}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = tool.label,
                                            tint = TextPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = tool.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (tool.badge != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = StudioCyanBright,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(end = 6.dp)
                                    ) {
                                        Text(
                                            text = tool.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Trending Preview Strip at bottom of Edit tab
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trending templates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCoral,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable(onClick = onOpenTemplates)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(STUDIO_TEMPLATES.take(5), key = { it.id }) { tpl ->
                    TemplateGridCard(
                        template = tpl,
                        onClick = { onOpenTool("tpl:${tpl.id}") },
                        modifier = Modifier.width(142.dp)
                    )
                }
            }
        }
    }
}

/**
 * Templates Feed Tab matching the clean search bar + AutoCut button + category filter chips +
 * 2-column vertical Reels-style template grid.
 */
@Composable
fun TemplatesFeedTab(
    initialSearchQuery: String = "",
    onPreviewTemplate: (StudioTemplate) -> Unit,
    onAutoCut: () -> Unit,
) {
    var searchQuery by remember(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = remember(searchQuery, selectedCategory) {
        STUDIO_TEMPLATES.filter { tpl ->
            val catMatch = selectedCategory == "All" || tpl.category.equals(selectedCategory, ignoreCase = true)
            val queryMatch = searchQuery.isBlank() ||
                tpl.title.contains(searchQuery, ignoreCase = true) ||
                tpl.subtitle.contains(searchQuery, ignoreCase = true) ||
                tpl.category.contains(searchQuery, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Search Bar + AutoCut button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ReelNova templates", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioSurface,
                    unfocusedContainerColor = StudioSurface,
                    focusedBorderColor = ElectricCoral,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("templates_search_input")
            )

            Surface(
                onClick = onAutoCut,
                shape = RoundedCornerShape(14.dp),
                color = StudioSurface,
                modifier = Modifier
                    .height(52.dp)
                    .testTag("templates_autocut_btn")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = "AutoCut", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Text("AutoCut", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TEMPLATE_CATEGORIES, key = { it }) { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = {
                        Text(
                            text = if (cat == "All") "For You" else cat,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color.White,
                        selectedLabelColor = TextPrimary,
                        containerColor = StudioSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutlineSubtle,
                        selectedBorderColor = TextPrimary,
                        selectedBorderWidth = 1.5.dp
                    ),
                    modifier = Modifier.testTag("tpl_feed_cat_${cat.lowercase().replace(" ", "_")}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 2-Column Vertical Template Grid
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filtered.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tpl ->
                        TemplateGridCard(
                            template = tpl,
                            onClick = { onPreviewTemplate(tpl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateGridCard(
    template: StudioTemplate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = if (LocalInspectionMode.current) painterResource(template.imageRes) else null
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("template_grid_${template.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4.1f)
                .clip(RoundedCornerShape(14.dp))
                .background(StudioSurface)
        ) {
            AsyncImage(
                model = template.imageRes,
                contentDescription = template.title,
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.62f)
                        )
                    )
            )
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${template.clipsCount} clips • 0:${template.durationSec.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }
        Text(
            text = template.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${template.motionEffect.label} • ${template.subtitle}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Full-screen vertical Reels-style Template Preview matching screenshot 6:
 * Live animated motion FX preview, right-side Like/Bookmark/Share actions,
 * bottom metadata tags, and prominent cyan "Use template" CTA button.
 */
@Composable
fun TemplatePreviewOverlay(
    template: StudioTemplate,
    onDismiss: () -> Unit,
    onUseTemplate: (StudioTemplate) -> Unit,
    onShareTemplate: (StudioTemplate) -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var liked by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var playhead by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(template.id) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    playhead = (playhead + dt / template.durationSec.coerceAtLeast(4)).mod(1f)
                }
                last = now
            }
        }
    }

    val sec = playhead * template.durationSec
    val beatPhase = (sec * 2f) % 1f
    val pulse = (1f - beatPhase).coerceIn(0f, 1f).pow(3)
    val scale = when (template.motionEffect) {
        MotionEffect.ZOOM_BEAT -> 1.0f + pulse * 0.12f
        MotionEffect.KEN_BURNS -> 1.0f + playhead * 0.16f
        MotionEffect.SHAKE -> 1.06f + pulse * 0.04f
        MotionEffect.RGB_GLITCH -> 1.03f + (if (beatPhase < 0.2f) 0.04f else 0f)
        MotionEffect.CINEMA_FADE -> 1.02f + sin(playhead * PI).toFloat() * 0.05f
        else -> 1f
    }
    val tx = if (template.motionEffect == MotionEffect.SHAKE) sin(sec * 48f) * 14f * pulse else 0f
    val preview = if (LocalInspectionMode.current) painterResource(template.imageRes) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AsyncImage(
            model = template.imageRes,
            contentDescription = template.title,
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = tx
                }
        )

        if (template.motionEffect == MotionEffect.FLASH_CUT && beatPhase < 0.2f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = pulse * 0.45f))
            )
        }

        // Gradient scrim for controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.52f),
                        0.25f to Color.Transparent,
                        0.60f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )

        // Top Back button
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 12.dp, start = 8.dp)
                .testTag("preview_back_btn")
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        // Right-side social action rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 108.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            IconButton(onClick = { liked = !liked }) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like template",
                    tint = if (liked) Color(0xFFFF4D79) else Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(onClick = { saved = !saved }) {
                Icon(
                    imageVector = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark template",
                    tint = if (saved) StudioCyanBright else Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(onClick = { onShareTemplate(template) }) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share template",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Bottom info + Cyan "Use template" button
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "ReelNova Studio • ${template.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioCyanBright,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = template.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "★ ${template.motionEffect.label}   •   ${template.preset.label}   •   0:${template.durationSec.toString().padStart(2, '0')}   •   ${template.clipsCount} clips",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Button(
                onClick = { onUseTemplate(template) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioCyanBright,
                    contentColor = Color(0xFF0A141A)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("use_template_cta")
            ) {
                Text(
                    text = "Use template",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
