package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PuneMetroKnowledgeBase
import com.example.data.StationChoice
import com.example.model.AppLanguage
import com.example.model.CostTimeComparisonResult
import com.example.model.EstimatorOption
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.SkeletonLoadingCard
import com.example.ui.theme.MetroAqua
import com.example.ui.theme.MetroPink
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.StatusDelayedBg
import com.example.ui.theme.StatusDelayedFg
import com.example.ui.theme.StatusOperationalBg
import com.example.ui.theme.StatusOperationalFg
import com.example.viewmodel.AiUiState

@Composable
fun EstimatorTabScreen(
    language: AppLanguage,
    origin: String,
    destination: String,
    isPeakHour: Boolean,
    usesNcmcCard: Boolean,
    estimatorState: AiUiState<CostTimeComparisonResult>,
    isSpeaking: Boolean,
    onOriginChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onSwapStations: () -> Unit,
    onPeakHourChange: (Boolean) -> Unit,
    onUsesNcmcChange: (Boolean) -> Unit,
    onCalculate: () -> Unit,
    onReadAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.MARATHI -> "स्मार्ट खर्च व वेळ तुलना (Bus vs Auto)"
                        AppLanguage.HINDI -> "स्मार्ट खर्च और समय अनुमान (Bus vs Auto)"
                        AppLanguage.ENGLISH -> "Smart Cost & Time Estimator"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                StationDropdownSelector(
                    label = "Origin Station",
                    selectedStation = origin,
                    stations = PuneMetroKnowledgeBase.estimatorStations,
                    onStationSelected = onOriginChange,
                    testTag = "estimator_origin_dropdown"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = onSwapStations,
                        modifier = Modifier.testTag("swap_stations_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = "Swap origin and destination",
                            tint = MetroPurple
                        )
                    }
                }

                StationDropdownSelector(
                    label = "Destination Station / Hub",
                    selectedStation = destination,
                    stations = PuneMetroKnowledgeBase.estimatorStations,
                    onStationSelected = onDestinationChange,
                    testTag = "estimator_destination_dropdown"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isPeakHour,
                        onClick = { onPeakHourChange(!isPeakHour) },
                        label = {
                            Text(if (isPeakHour) "Peak Hour (6m)" else "Off-Peak (11m)")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = usesNcmcCard,
                        onClick = { onUsesNcmcChange(!usesNcmcCard) },
                        label = {
                            Text(if (usesNcmcCard) "One Pune NCMC" else "QR Ticket")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = onCalculate,
                    enabled = estimatorState !is AiUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = MetroPurple),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("calculate_estimate_button")
                ) {
                    Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compare Option A vs Option B", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        when (estimatorState) {
            AiUiState.Idle -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Select any two Pune Metro stations above (including phased Pink Line 3 stations) to compare Metro + PMPML Feeder vs Metro + Shared/Direct Auto with exact interchange buffer times.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            AiUiState.Loading -> {
                SkeletonLoadingCard(
                    title = "Calculating Fares & Buffers...",
                    subtitle = "Factoring Maha Metro ₹10–₹35, Pink Line ₹12–₹62, District Court footbridge & PMPML feeders."
                )
            }
            is AiUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = estimatorState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is AiUiState.Success -> {
                ComparisonResultsSection(
                    result = estimatorState.data,
                    language = language,
                    isSpeaking = isSpeaking,
                    onReadAloud = onReadAloud,
                    onStopSpeaking = onStopSpeaking
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationDropdownSelector(
    label: String,
    selectedStation: String,
    stations: List<StationChoice>,
    onStationSelected: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedStation,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            stations.forEach { station ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (station.isClosedUpcoming) Color(0xFFC62828)
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = station.lineTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (station.isClosedUpcoming) Color(0xFFC62828)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onStationSelected(station.name)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ComparisonResultsSection(
    result: CostTimeComparisonResult,
    language: AppLanguage,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("estimator_comparison_results")
    ) {
        if (!result.closedStationWarning.isNullOrBlank()) {
            Surface(
                color = Color(0xFFFFEBEE),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = Color(0xFFC62828),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = result.closedStationWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7F0000)
                    )
                }
            }
        }

        if (!result.interchangeNotice.isNullOrBlank()) {
            Surface(
                color = StatusDelayedBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = result.interchangeNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusDelayedFg,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 520.dp
            if (sideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OptionComparisonCard(
                        option = result.optionABus,
                        isEcoBusOption = true,
                        modifier = Modifier.weight(1f)
                    )
                    OptionComparisonCard(
                        option = result.optionBAuto,
                        isEcoBusOption = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OptionComparisonCard(
                        option = result.optionABus,
                        isEcoBusOption = true,
                        modifier = Modifier.weight(1f)
                    )
                    OptionComparisonCard(
                        option = result.optionBAuto,
                        isEcoBusOption = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recommendation Summary & Read Aloud
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val savings = (result.optionBAuto.totalFareInr - result.optionABus.totalFareInr).coerceAtLeast(0)
                val timeSaved = (result.optionABus.totalMinutes - result.optionBAuto.totalMinutes).coerceAtLeast(0)
                Text(
                    text = "Option A saves ₹$savings • Option B saves $timeSaved mins",
                    style = MaterialTheme.typography.titleSmall,
                    color = MetroPurple
                )
                Text(
                    text = result.recommendationSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ReadAloudButton(
                    isSpeaking = isSpeaking,
                    language = language,
                    onReadClick = {
                        onReadAloud(
                            "${result.optionABus.title}: ₹${result.optionABus.totalFareInr}, ${result.optionABus.totalMinutes} minutes. " +
                                "${result.optionBAuto.title}: ₹${result.optionBAuto.totalFareInr}, ${result.optionBAuto.totalMinutes} minutes. " +
                                result.recommendationSummary
                        )
                    },
                    onStopClick = onStopSpeaking,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun OptionComparisonCard(
    option: EstimatorOption,
    isEcoBusOption: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isEcoBusOption) MetroAqua else MetroPink
    val badgeBg = if (isEcoBusOption) StatusOperationalBg else MetroPink.copy(alpha = 0.12f)
    val badgeFg = if (isEcoBusOption) StatusOperationalFg else MetroPink

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isEcoBusOption) Icons.Filled.DirectionsBus else Icons.Filled.LocalTaxi,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isEcoBusOption) "Option A" else "Option B",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = option.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = option.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "₹${option.totalFareInr}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent
                )
                Text(
                    text = "${option.totalMinutes} min",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Text(
                text = "Metro: ₹${option.metroFareInr} (${option.metroMinutes}m)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Buffer: ${option.interchangeBufferMinutes}m",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Last-mile: ₹${option.lastMileFareInr} (${option.lastMileMinutes}m)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = option.exitGateAndModeDetail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
