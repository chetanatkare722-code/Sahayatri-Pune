package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.LineOperationalStatus
import com.example.model.LineStatusInfo
import com.example.model.MetroLine
import com.example.ui.theme.MetroAqua
import com.example.ui.theme.MetroPink
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.StatusDelayedBg
import com.example.ui.theme.StatusDelayedFg
import com.example.ui.theme.StatusMaintenanceBg
import com.example.ui.theme.StatusMaintenanceFg
import com.example.ui.theme.StatusOperationalBg
import com.example.ui.theme.StatusOperationalFg

@Composable
fun SahayatriTopHeader(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    userName: String,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MetroPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Train,
                            contentDescription = "Sahayatri Pune Metro",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Sahayatri Pune",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Hi, $userName • Purple • Aqua • Pink",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onSignOutClick,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Language Switcher: मराठी | हिंदी | English
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    val selected = lang == selectedLanguage
                    Surface(
                        color = if (selected) MetroPurple else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onLanguageSelected(lang) }
                            .testTag("lang_switch_${lang.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = lang.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceStatusDashboard(
    lineStatuses: List<LineStatusInfo>,
    onSimulateCycle: () -> Unit,
    onResetLive: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val issueLines = remember(lineStatuses) {
        lineStatuses.filter { it.status != LineOperationalStatus.OPERATIONAL }
    }
    val isSimulating = remember(lineStatuses) { lineStatuses.any { it.isSimulated } }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp)
                    .testTag("service_status_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Live Metro Service Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isSimulating) {
                            Surface(
                                color = StatusDelayedBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Simulated",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusDelayedFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        lineStatuses.forEach { info ->
                            CompactLineStatusChip(info)
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse service status" else "Expand service status",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Alert banner whenever a line is Delayed or Maintenance
            if (issueLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = StatusDelayedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Service alert",
                            tint = StatusDelayedFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = issueLines.joinToString(" • ") { "${it.line.title}: ${it.headline}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDelayedFg,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    lineStatuses.forEach { info ->
                        DetailedLineStatusRow(info)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSimulateCycle,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("simulate_status_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simulate Live Update", style = MaterialTheme.typography.labelMedium)
                        }
                        if (isSimulating) {
                            OutlinedButton(
                                onClick = onResetLive,
                                modifier = Modifier.testTag("reset_status_button")
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactLineStatusChip(info: LineStatusInfo) {
    val lineColor = colorForLine(info.line)
    val dotColor = when (info.status) {
        LineOperationalStatus.OPERATIONAL -> StatusOperationalFg
        LineOperationalStatus.DELAYED -> StatusDelayedFg
        LineOperationalStatus.MAINTENANCE -> StatusMaintenanceFg
    }
    Surface(
        color = lineColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, lineColor.copy(alpha = 0.28f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = when (info.line) {
                    MetroLine.PURPLE -> "Purple"
                    MetroLine.AQUA -> "Aqua"
                    MetroLine.PINK -> "Pink 3"
                },
                style = MaterialTheme.typography.labelSmall,
                color = lineColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun DetailedLineStatusRow(info: LineStatusInfo) {
    val lineColor = colorForLine(info.line)
    val (statusBg, statusFg) = when (info.status) {
        LineOperationalStatus.OPERATIONAL -> StatusOperationalBg to StatusOperationalFg
        LineOperationalStatus.DELAYED -> StatusDelayedBg to StatusDelayedFg
        LineOperationalStatus.MAINTENANCE -> StatusMaintenanceBg to StatusMaintenanceFg
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(lineColor)
                    )
                    Text(
                        text = "${info.line.title} (${info.line.corridor})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(color = statusBg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = info.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = info.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Headway: ${info.headwayMinutes} • ${info.line.operatorName} • ${info.lastUpdatedText}",
                style = MaterialTheme.typography.labelSmall,
                color = lineColor
            )
        }
    }
}

@Composable
fun MetroLineBadge(lineText: String, modifier: Modifier = Modifier) {
    val color = when {
        lineText.contains("Purple", ignoreCase = true) -> MetroPurple
        lineText.contains("Aqua", ignoreCase = true) -> MetroAqua
        else -> MetroPink
    }
    Surface(
        color = color,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = lineText,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ReadAloudButton(
    isSpeaking: Boolean,
    language: AppLanguage,
    onReadClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val readLabel = when (language) {
        AppLanguage.MARATHI -> "ऐका (Read Aloud)"
        AppLanguage.HINDI -> "सुनें (Read Aloud)"
        AppLanguage.ENGLISH -> "Read Aloud"
    }
    val stopLabel = when (language) {
        AppLanguage.MARATHI -> "थांबवा (Stop)"
        AppLanguage.HINDI -> "रोकें (Stop)"
        AppLanguage.ENGLISH -> "Stop Reading"
    }
    FilledTonalButton(
        onClick = { if (isSpeaking) onStopClick() else onReadClick() },
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isSpeaking) MetroPink.copy(alpha = 0.14f) else MetroPurple.copy(alpha = 0.12f),
            contentColor = if (isSpeaking) MetroPink else MetroPurple
        ),
        modifier = modifier
            .height(44.dp)
            .testTag("read_aloud_button")
    ) {
        Icon(
            imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isSpeaking) stopLabel else readLabel,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isSpeaking) stopLabel else readLabel,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun SkeletonLoadingCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 200f)
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MetroPurple
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush)
            )
        }
    }
}

fun colorForLine(line: MetroLine): Color = when (line) {
    MetroLine.PURPLE -> MetroPurple
    MetroLine.AQUA -> MetroAqua
    MetroLine.PINK -> MetroPink
}
