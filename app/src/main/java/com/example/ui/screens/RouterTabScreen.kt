package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.PuneMetroKnowledgeBase
import com.example.model.AppLanguage
import com.example.model.MetroLeg
import com.example.model.RouteGuidanceResult
import com.example.model.SavedTrip
import com.example.ui.components.MetroLineBadge
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.SkeletonLoadingCard
import com.example.ui.theme.MetroAqua
import com.example.ui.theme.MetroPink
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.StatusDelayedBg
import com.example.ui.theme.StatusDelayedFg
import com.example.viewmodel.AiUiState
import com.example.viewmodel.TripsUiState
import com.example.voice.VoiceListenState

@Composable
fun RouterTabScreen(
    language: AppLanguage,
    query: String,
    onQueryChange: (String) -> Unit,
    routerState: AiUiState<RouteGuidanceResult>,
    savedTripsState: TripsUiState,
    handsFreeAutoSpeak: Boolean,
    onToggleHandsFreeAutoSpeak: () -> Unit,
    listenState: VoiceListenState,
    isSpeaking: Boolean,
    onStartVoice: (preferAudioFallback: Boolean) -> Unit,
    onStopVoice: () -> Unit,
    onSubmitTextRoute: (String?, AppLanguage?) -> Unit,
    onReadAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSaveRoute: (RouteGuidanceResult) -> Unit,
    onDeleteTrip: (String) -> Unit,
    onOpenEstimator: (String, String) -> Unit,
    voiceErrorMessage: String?,
    onDismissVoiceError: () -> Unit
) {
    val context = LocalContext.current
    var pendingAudioMode by remember { mutableStateOf(false) }
    var micPermissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDeniedMsg = null
            onStartVoice(pendingAudioMode)
        } else {
            micPermissionDeniedMsg = when (language) {
                AppLanguage.MARATHI -> "मायक्रोफोन परवानगी नाकारली आहे. कृपया खाली टाइप करा किंवा सेटिंग्जमधून परवानगी द्या."
                AppLanguage.HINDI -> "माइक्रोफ़ोन की अनुमति नहीं मिली। कृपया नीचे टाइप करें या सेटिंग्स से अनुमति दें।"
                AppLanguage.ENGLISH -> "Microphone permission denied. Type your route below or enable mic in app settings."
            }
        }
    }

    fun triggerVoice(audioFallback: Boolean) {
        onDismissVoiceError()
        if (listenState != VoiceListenState.Idle) {
            onStopVoice()
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            micPermissionDeniedMsg = null
            onStartVoice(audioFallback)
        } else {
            pendingAudioMode = audioFallback
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Hands-Free Voice & Text Input Card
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (language) {
                                AppLanguage.MARATHI -> "व्हॉइस व मजकूर मार्ग सहप्रवासी"
                                AppLanguage.HINDI -> "वॉइस और टेक्स्ट रूट को-पायलट"
                                AppLanguage.ENGLISH -> "Hands-Free Route Co-Pilot"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.MARATHI -> "मराठी, हिंदी किंवा English मध्ये बोला किंवा टाइप करा"
                                AppLanguage.HINDI -> "मराठी, हिंदी या English में बोलें या लिखें"
                                AppLanguage.ENGLISH -> "Speak or type in Marathi, Hindi, or English"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilterChip(
                        selected = handsFreeAutoSpeak,
                        onClick = onToggleHandsFreeAutoSpeak,
                        label = {
                            Text(
                                text = if (handsFreeAutoSpeak) "Auto-TTS On" else "Auto-TTS Off",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("hands_free_tts_toggle")
                    )
                }

                // Large Hands-Free Microphone CTA
                val isListening = listenState != VoiceListenState.Idle
                val micBg by animateColorAsState(
                    targetValue = if (isListening) MetroPink else MetroPurple,
                    label = "mic_bg"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { triggerVoice(audioFallback = false) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = micBg,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("voice_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Start hands-free voice",
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (listenState) {
                                is VoiceListenState.ListeningSpeech -> "Listening (${language.shortLabel})... Tap to Stop"
                                VoiceListenState.RecordingAudioFallback -> "Recording Voice... Tap to Send"
                                VoiceListenState.Idle -> when (language) {
                                    AppLanguage.MARATHI -> "बोलून विचारा (Tap & Speak)"
                                    AppLanguage.HINDI -> "बोलकर पूछें (Tap & Speak)"
                                    AppLanguage.ENGLISH -> "Tap & Speak Route"
                                }
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // Direct Gemini Multimodal Audio Clip button
                    Surface(
                        color = MetroAqua.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { triggerVoice(audioFallback = true) }
                            .testTag("voice_audio_clip_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = "Record voice note directly to Gemini",
                                tint = MetroAqua,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Live Listening Partial Transcript Indicator
                if (listenState is VoiceListenState.ListeningSpeech && listenState.partialText.isNotBlank()) {
                    Surface(
                        color = MetroPink.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "“${listenState.partialText}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MetroPink,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                val activeMicMsg = micPermissionDeniedMsg ?: voiceErrorMessage
                if (!activeMicMsg.isNullOrBlank()) {
                    Surface(
                        color = StatusDelayedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeMicMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDelayedFg,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Text Input Field
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = when (language) {
                                AppLanguage.MARATHI -> "उदा. Civil Court वरून Hinjewadi Phase 2 कसं जायचं?"
                                AppLanguage.HINDI -> "जैसे: Vanaz से Infosys Phase 2 कैसे जाएं?"
                                AppLanguage.ENGLISH -> "e.g. How do I reach Infosys Phase 2 from Vanaz?"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmitTextRoute(null, null) }),
                    trailingIcon = {
                        IconButton(
                            onClick = { onSubmitTextRoute(null, null) },
                            enabled = query.isNotBlank() && routerState !is AiUiState.Loading,
                            modifier = Modifier.testTag("send_route_query_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Find route",
                                tint = MetroPurple
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("route_query_input")
                )

                // Quick-Tap Demo Pills
                Text(
                    text = "Quick Demo Queries (1-Tap):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PuneMetroKnowledgeBase.sampleQueries.forEachIndexed { idx, pill ->
                        Surface(
                            color = MetroPurple.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, MetroPurple.copy(alpha = 0.25f), RoundedCornerShape(50))
                                .clickable { onSubmitTextRoute(pill.query, pill.language) }
                                .testTag("sample_query_pill_$idx")
                        ) {
                            Text(
                                text = pill.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MetroPurple,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Route Output State
        when (routerState) {
            AiUiState.Idle -> {
                EmptyRouterHintCard(language)
            }
            AiUiState.Loading -> {
                SkeletonLoadingCard(
                    title = when (language) {
                        AppLanguage.MARATHI -> "पुणे मेट्रो मार्ग शोधत आहे..."
                        AppLanguage.HINDI -> "पुणे मेट्रो रूट तैयार हो रहा है..."
                        AppLanguage.ENGLISH -> "Finding Pune Metro & Feeder Route..."
                    },
                    subtitle = "Checking Pink Line 3 active stations, District Court footbridge & PMPML shuttles."
                )
            }
            is AiUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = routerState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is AiUiState.Success -> {
                RouteResultCard(
                    route = routerState.data,
                    language = language,
                    isSpeaking = isSpeaking,
                    onReadAloud = onReadAloud,
                    onStopSpeaking = onStopSpeaking,
                    onSaveRoute = { onSaveRoute(routerState.data) },
                    onCompareCost = {
                        onOpenEstimator(routerState.data.originLabel, routerState.data.destinationLabel)
                    }
                )
            }
        }

        // Saved Trips Section (Firestore)
        SavedTripsSection(
            tripsState = savedTripsState,
            onLoadTrip = { trip ->
                onSubmitTextRoute(
                    "Route from ${trip.origin} to ${trip.destination}",
                    AppLanguage.fromStored(trip.languageCode)
                )
            },
            onDeleteTrip = onDeleteTrip
        )
    }
}

@Composable
private fun EmptyRouterHintCard(language: AppLanguage) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = when (language) {
                    AppLanguage.MARATHI -> "सहाय्यासाठी तयार!"
                    AppLanguage.HINDI -> "सफर के लिए तैयार!"
                    AppLanguage.ENGLISH -> "Ready to Guide Your Commute"
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (language) {
                    AppLanguage.MARATHI -> "वरचा माइक दाबा किंवा नमुना प्रश्न निवडा — District Court इंटरचेंज, बंद स्थानकांचा अलर्ट आणि PMPML फीडर बसची माहिती तात्काळ मिळेल."
                    AppLanguage.HINDI -> "ऊपर माइक दबाएं या कोई सैंपल चुनें — District Court फुटब्रिज, बंद स्टेशन अलर्ट और PMPML फीडर बस की पूरी जानकारी तुरंत मिलेगी।"
                    AppLanguage.ENGLISH -> "Tap the microphone or a sample query above for District Court interchange rules, closed Pink Line station alerts, exit gates, and PMPML feeder matches."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RouteResultCard(
    route: RouteGuidanceResult,
    language: AppLanguage,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSaveRoute: () -> Unit,
    onCompareCost: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("route_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Origin -> Destination Header & Fare/Time Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${route.originLabel} → ${route.destinationLabel}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = route.routeSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Surface(color = MetroPurple.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "₹${route.totalEstimatedFareInr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MetroPurple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${route.totalEstimatedMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = MetroAqua
                    )
                }
            }

            // Closed-Station Alert
            if (!route.closedStationAlert.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFEF9A9A), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Closed station alert",
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Closed Station Alert (Pink Line 3)",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFC62828)
                            )
                            Text(
                                text = route.closedStationAlert,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7F0000)
                            )
                        }
                    }
                }
            }

            // District Court Interchange Alert
            if (!route.interchangeAlert.isNullOrBlank()) {
                Surface(
                    color = StatusDelayedBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StatusDelayedFg.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Interchange rule",
                            tint = StatusDelayedFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "District Court Interchange & Ticket Rule",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusDelayedFg
                            )
                            Text(
                                text = route.interchangeAlert,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF5D2900)
                            )
                        }
                    }
                }
            }

            // Metro Legs Timeline
            route.metroLegs.forEachIndexed { idx, leg ->
                MetroLegTimelineRow(leg = leg, legNumber = idx + 1)
            }

            // Exit Gate & Last-Mile Match
            Surface(
                color = MetroAqua.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Exit Gate & Last-Mile Match",
                        style = MaterialTheme.typography.titleSmall,
                        color = MetroAqua
                    )
                    LastMileDetailRow(
                        icon = Icons.Filled.DoorFront,
                        label = "Exit Gate",
                        value = route.lastMile.exitGate
                    )
                    if (route.lastMile.pmpmlBusRoutes.isNotBlank()) {
                        LastMileDetailRow(
                            icon = Icons.Filled.DirectionsBus,
                            label = "PMPML Feeder",
                            value = route.lastMile.pmpmlBusRoutes
                        )
                    }
                    if (route.lastMile.sharedAutoLocation.isNotBlank()) {
                        LastMileDetailRow(
                            icon = Icons.Filled.LocalTaxi,
                            label = "Shared Auto",
                            value = route.lastMile.sharedAutoLocation
                        )
                    }
                    if (route.lastMile.walkingTip.isNotBlank()) {
                        Text(
                            text = route.lastMile.walkingTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Step-by-Step Instructions
            if (route.stepByStepInstructions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Text(
                    text = when (language) {
                        AppLanguage.MARATHI -> "पायरी-पायरीने मार्गदर्शन"
                        AppLanguage.HINDI -> "कदम-दर-कदम निर्देश"
                        AppLanguage.ENGLISH -> "Step-by-Step Instructions"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                route.stepByStepInstructions.forEachIndexed { index, step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MetroPurple.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MetroPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Action Buttons: Read Aloud, Save Route, Compare Cost
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val speechText = remember(route) {
                    buildString {
                        append(route.routeSummary)
                        if (!route.closedStationAlert.isNullOrBlank()) append(". ").append(route.closedStationAlert)
                        if (!route.interchangeAlert.isNullOrBlank()) append(". ").append(route.interchangeAlert)
                        if (route.stepByStepInstructions.isNotEmpty()) {
                            append(". ").append(route.stepByStepInstructions.joinToString(". "))
                        }
                    }
                }
                ReadAloudButton(
                    isSpeaking = isSpeaking,
                    language = language,
                    onReadClick = { onReadAloud(speechText) },
                    onStopClick = onStopSpeaking,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onSaveRoute,
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("save_route_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkBorder,
                        contentDescription = "Save route",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
            }

            OutlinedButton(
                onClick = onCompareCost,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("compare_cost_shortcut_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CompareArrows,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compare Metro + Bus vs Auto Cost")
            }
        }
    }
}

@Composable
private fun MetroLegTimelineRow(leg: MetroLeg, legNumber: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetroLineBadge(lineText = "Leg $legNumber: ${leg.line} Line")
                    Text(
                        text = "${leg.estimatedMinutes} min • ₹${leg.fareInr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "${leg.boardingStation} → ${leg.alightingStation}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (leg.direction.isNotBlank()) {
                Text(
                    text = "Direction: ${leg.direction}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (leg.notes.isNotBlank()) {
                Text(
                    text = leg.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LastMileDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MetroAqua,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MetroAqua
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SavedTripsSection(
    tripsState: TripsUiState,
    onLoadTrip: (SavedTrip) -> Unit,
    onDeleteTrip: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = null,
                    tint = MetroPurple,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Saved Commutes",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            when (tripsState) {
                TripsUiState.Loading -> {
                    Text(
                        text = "Loading saved routes...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is TripsUiState.Error -> {
                    Text(
                        text = tripsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is TripsUiState.Success -> {
                    if (tripsState.trips.isEmpty()) {
                        Text(
                            text = "No saved routes yet. Plan any route above and tap Save.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        tripsState.trips.forEach { trip ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onLoadTrip(trip) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${trip.origin} → ${trip.destination}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${trip.lineSummary} • ₹${trip.estimatedFareInr} • ${trip.estimatedMinutes} min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTrip(trip.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete saved trip",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
}
