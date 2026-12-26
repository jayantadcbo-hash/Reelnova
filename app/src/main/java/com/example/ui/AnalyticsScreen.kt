package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.CreativeProject
import com.example.data.EffectPreset
import com.example.data.SocialPlatform
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AnalyticsScreen(
    language: AppLanguage,
    projectsState: StreamUiState<List<CreativeProject>>,
    onOpenProject: (CreativeProject) -> Unit,
    onUpdateMetrics: (String, Long, Long, Long) -> Unit,
    onDeleteProject: (String) -> Unit,
) {
    val strings = stringsFor(language)
    var editingMetricsProject by remember { mutableStateOf<CreativeProject?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (projectsState) {
            is StreamUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCoral)
                }
            }
            is StreamUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(projectsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is StreamUiState.Success -> {
                val projects = projectsState.data
                val totalViews = remember(projects) { projects.sumOf { it.viewsCount } }
                val totalLikes = remember(projects) { projects.sumOf { it.likesCount } }
                val totalShares = remember(projects) { projects.sumOf { it.sharesCount } }
                val platformCounts = remember(projects) {
                    SocialPlatform.entries.map { platform ->
                        platform to projects.count { p -> p.sharedPlatforms.contains(platform.displayName) }
                    }
                }
                val effectCounts = remember(projects) {
                    projects.groupingBy { EffectPreset.fromId(it.effectPreset) }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .take(4)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyberMint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Insights, contentDescription = null, tint = CyberMint)
                            }
                            Column {
                                Text(strings.analyticsTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                                Text("Live Firestore metrics", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }

                    // 2x2 KPI Grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiCard(
                                    label = strings.totalProjects,
                                    value = projects.size.toString(),
                                    icon = Icons.Rounded.AutoAwesome,
                                    accent = StudioViolet,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiCard(
                                    label = strings.totalViews,
                                    value = formatCompact(totalViews),
                                    icon = Icons.Rounded.Visibility,
                                    accent = CyberMint,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiCard(
                                    label = strings.totalLikes,
                                    value = formatCompact(totalLikes),
                                    icon = Icons.Rounded.Favorite,
                                    accent = ElectricCoral,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiCard(
                                    label = strings.totalShares,
                                    value = formatCompact(totalShares),
                                    icon = Icons.Rounded.Share,
                                    accent = StudioAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Platform Share Distribution Bar Chart (Custom Compose Canvas)
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioOutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.BarChart, contentDescription = null, tint = ElectricCoral, modifier = Modifier.size(18.dp))
                                    Text(strings.platformBreakdown, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                }

                                val maxCount = (platformCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                ) {
                                    val barCount = platformCounts.size
                                    val slotW = size.width / barCount
                                    val barW = slotW * 0.48f
                                    platformCounts.forEachIndexed { i, (platform, count) ->
                                        val ratio = count.toFloat() / maxCount.toFloat()
                                        val barH = (size.height * 0.85f * ratio).coerceAtLeast(8f)
                                        val left = i * slotW + (slotW - barW) / 2f
                                        drawRoundRect(
                                            color = Color(0xFF232334),
                                            topLeft = Offset(left, 0f),
                                            size = Size(barW, size.height * 0.88f),
                                            cornerRadius = CornerRadius(14f, 14f)
                                        )
                                        drawRoundRect(
                                            color = platform.accentColor,
                                            topLeft = Offset(left, size.height * 0.88f - barH),
                                            size = Size(barW, barH),
                                            cornerRadius = CornerRadius(14f, 14f)
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth()) {
                                    platformCounts.forEach { (platform, count) ->
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = platform.accentColor
                                            )
                                            Text(
                                                text = platform.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Top Effects
                    if (effectCounts.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioOutlineSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(strings.topEffects, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    val maxEffect = effectCounts.maxOf { it.value }.coerceAtLeast(1)
                                    effectCounts.forEach { (preset, count) ->
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(preset.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                                Text("$count", style = MaterialTheme.typography.labelSmall, color = preset.swatchColor)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(CircleShape)
                                                    .background(StudioSurfaceHigh)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(count.toFloat() / maxEffect.toFloat())
                                                        .height(8.dp)
                                                        .clip(CircleShape)
                                                        .background(preset.swatchColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Project Metrics List
                    if (projects.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioOutlineSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.emptyProjectsHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(projects, key = { it.id }) { project ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioOutlineSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenProject(project) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = project.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${project.viewsCount} views • ${project.likesCount} likes • ${project.sharesCount} shares",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingMetricsProject = project },
                                        modifier = Modifier.testTag("edit_metrics_${project.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = strings.logMetrics, tint = CyberMint)
                                    }
                                    IconButton(
                                        onClick = { onDeleteProject(project.id) },
                                        modifier = Modifier.testTag("delete_project_${project.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingMetricsProject?.let { proj ->
        MetricsEditorDialog(
            project = proj,
            onDismiss = { editingMetricsProject = null },
            onSave = { views, likes, shares ->
                onUpdateMetrics(proj.id, views, likes, shares)
                editingMetricsProject = null
            }
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MetricsEditorDialog(
    project: CreativeProject,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long) -> Unit
) {
    var viewsText by remember { mutableStateOf(project.viewsCount.toString()) }
    var likesText by remember { mutableStateOf(project.likesCount.toString()) }
    var sharesText by remember { mutableStateOf(project.sharesCount.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Update Stats • ${project.title}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = viewsText,
                    onValueChange = { viewsText = it.filter(Char::isDigit) },
                    label = { Text("Views") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = likesText,
                    onValueChange = { likesText = it.filter(Char::isDigit) },
                    label = { Text("Likes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = sharesText,
                    onValueChange = { sharesText = it.filter(Char::isDigit) },
                    label = { Text("Shares") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        viewsText.toLongOrNull() ?: project.viewsCount,
                        likesText.toLongOrNull() ?: project.likesCount,
                        sharesText.toLongOrNull() ?: project.sharesCount
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatCompact(n: Long): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", n / 1_000_000.0)
    n >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", n / 1_000.0)
    else -> n.toString()
}
