package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiTransitRepository
import com.example.data.PuneMetroFirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.SahayatriTopHeader
import com.example.ui.components.ServiceStatusDashboard
import com.example.ui.screens.EstimatorTabScreen
import com.example.ui.screens.RouterTabScreen
import com.example.ui.screens.ScannerTabScreen
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.SahayatriTheme
import com.example.viewmodel.SahayatriTab
import com.example.viewmodel.SahayatriViewModel
import com.example.voice.VoiceAndSpeechController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SahayatriTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName
            ?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Commuter"

        key(uid) {
            SahayatriMainShell(
                currentUserId = uid,
                userDisplayName = displayName
            )
        }
    }
}

@Composable
fun SahayatriMainShell(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: SahayatriViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SahayatriViewModel(
                    firestoreRepo = PuneMetroFirestoreRepository(db),
                    geminiRepo = GeminiTransitRepository(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val voiceController = remember(context) { VoiceAndSpeechController(context) }
    DisposableEffect(voiceController) {
        onDispose {
            voiceController.release()
        }
    }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val handsFreeAutoSpeak by viewModel.handsFreeAutoSpeak.collectAsStateWithLifecycle()
    val lineStatuses by viewModel.lineStatuses.collectAsStateWithLifecycle()

    val routerQuery by viewModel.routerQuery.collectAsStateWithLifecycle()
    val routerState by viewModel.routerState.collectAsStateWithLifecycle()
    val savedTripsState by viewModel.savedTripsState.collectAsStateWithLifecycle()
    val saveFeedback by viewModel.saveFeedback.collectAsStateWithLifecycle()

    val selectedBitmap by viewModel.selectedImage.collectAsStateWithLifecycle()
    val visionQuestion by viewModel.visionQuestion.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()

    val estimatorOrigin by viewModel.estimatorOrigin.collectAsStateWithLifecycle()
    val estimatorDestination by viewModel.estimatorDestination.collectAsStateWithLifecycle()
    val isPeakHour by viewModel.isPeakHour.collectAsStateWithLifecycle()
    val usesNcmcCard by viewModel.usesNcmcCard.collectAsStateWithLifecycle()
    val estimatorState by viewModel.estimatorState.collectAsStateWithLifecycle()

    val listenState by voiceController.listenState.collectAsStateWithLifecycle()
    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()

    var voiceErrorMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(saveFeedback) {
        val msg = saveFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSaveFeedback()
        }
    }

    BackHandler(enabled = selectedTab != SahayatriTab.ROUTER) {
        viewModel.selectTab(SahayatriTab.ROUTER)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                SahayatriTopHeader(
                    selectedLanguage = language,
                    onLanguageSelected = { viewModel.setLanguage(it) },
                    userName = userDisplayName,
                    onSignOutClick = {
                        voiceController.stopSpeaking()
                        voiceController.stopListeningOrRecording()
                        signOutUser(credentialManager, scope)
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        SahayatriTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = iconForTab(tab, selected),
                                        contentDescription = tab.label(language)
                                    )
                                },
                                label = { Text(tab.label(language)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MetroPurple,
                                    selectedTextColor = MetroPurple,
                                    indicatorColor = MetroPurple.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SahayatriTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = iconForTab(tab, selected),
                                        contentDescription = tab.label(language)
                                    )
                                },
                                label = { Text(tab.label(language)) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ServiceStatusDashboard(
                            lineStatuses = lineStatuses,
                            onSimulateCycle = { viewModel.cycleSimulatedStatus() },
                            onResetLive = { viewModel.resetLiveStatus() }
                        )

                        when (selectedTab) {
                            SahayatriTab.ROUTER -> {
                                RouterTabScreen(
                                    language = language,
                                    query = routerQuery,
                                    onQueryChange = { viewModel.updateRouterQuery(it) },
                                    routerState = routerState,
                                    savedTripsState = savedTripsState,
                                    handsFreeAutoSpeak = handsFreeAutoSpeak,
                                    onToggleHandsFreeAutoSpeak = { viewModel.toggleHandsFreeAutoSpeak() },
                                    listenState = listenState,
                                    isSpeaking = isSpeaking,
                                    onStartVoice = { preferAudio ->
                                        voiceController.startHandsFreeListening(
                                            language = language,
                                            preferAudioRecording = preferAudio,
                                            onRecognizedText = { spokenText ->
                                                viewModel.submitTextRoute(
                                                    queryOverride = spokenText,
                                                    onAutoSpeak = { reply, replyLang ->
                                                        voiceController.speak(reply, replyLang)
                                                    }
                                                )
                                            },
                                            onAudioRecorded = { bytes, mime ->
                                                viewModel.submitAudioRoute(
                                                    audioBytes = bytes,
                                                    mimeType = mime,
                                                    onAutoSpeak = { reply, replyLang ->
                                                        voiceController.speak(reply, replyLang)
                                                    }
                                                )
                                            },
                                            onError = { err ->
                                                voiceErrorMessage = err
                                            }
                                        )
                                    },
                                    onStopVoice = { voiceController.stopListeningOrRecording() },
                                    onSubmitTextRoute = { overrideQuery, overrideLang ->
                                        viewModel.submitTextRoute(
                                            queryOverride = overrideQuery,
                                            languageOverride = overrideLang,
                                            onAutoSpeak = { reply, replyLang ->
                                                voiceController.speak(reply, replyLang)
                                            }
                                        )
                                    },
                                    onReadAloud = { text -> voiceController.speak(text, language) },
                                    onStopSpeaking = { voiceController.stopSpeaking() },
                                    onSaveRoute = { route -> viewModel.saveCurrentRoute(route) },
                                    onDeleteTrip = { tripId -> viewModel.deleteSavedTrip(tripId) },
                                    onOpenEstimator = { origin, dest ->
                                        viewModel.openEstimatorWithStations(origin, dest)
                                    },
                                    voiceErrorMessage = voiceErrorMessage,
                                    onDismissVoiceError = { voiceErrorMessage = null }
                                )
                            }

                            SahayatriTab.SCANNER -> {
                                ScannerTabScreen(
                                    language = language,
                                    selectedBitmap = selectedBitmap,
                                    question = visionQuestion,
                                    onQuestionChange = { viewModel.updateVisionQuestion(it) },
                                    visionState = visionState,
                                    isSpeaking = isSpeaking,
                                    onImageReady = { bmp -> viewModel.onImageSelected(bmp) },
                                    onAnalyzeAgain = { viewModel.analyzeSelectedImage() },
                                    onReadAloud = { text -> voiceController.speak(text, language) },
                                    onStopSpeaking = { voiceController.stopSpeaking() }
                                )
                            }

                            SahayatriTab.ESTIMATOR -> {
                                EstimatorTabScreen(
                                    language = language,
                                    origin = estimatorOrigin,
                                    destination = estimatorDestination,
                                    isPeakHour = isPeakHour,
                                    usesNcmcCard = usesNcmcCard,
                                    estimatorState = estimatorState,
                                    isSpeaking = isSpeaking,
                                    onOriginChange = { viewModel.setEstimatorOrigin(it) },
                                    onDestinationChange = { viewModel.setEstimatorDestination(it) },
                                    onSwapStations = { viewModel.swapEstimatorStations() },
                                    onPeakHourChange = { viewModel.setPeakHour(it) },
                                    onUsesNcmcChange = { viewModel.setUsesNcmcCard(it) },
                                    onCalculate = { viewModel.runCostEstimate() },
                                    onReadAloud = { text -> voiceController.speak(text, language) },
                                    onStopSpeaking = { voiceController.stopSpeaking() }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

private fun iconForTab(tab: SahayatriTab, selected: Boolean) = when (tab) {
    SahayatriTab.ROUTER -> if (selected) Icons.Filled.AltRoute else Icons.Outlined.AltRoute
    SahayatriTab.SCANNER -> if (selected) Icons.Filled.QrCodeScanner else Icons.Outlined.QrCodeScanner
    SahayatriTab.ESTIMATOR -> if (selected) Icons.Filled.CompareArrows else Icons.Outlined.CompareArrows
}
