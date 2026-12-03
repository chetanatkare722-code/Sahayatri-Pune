package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GeminiTransitRepository
import com.example.data.PuneMetroFirestoreRepository
import com.example.data.PuneMetroKnowledgeBase
import com.example.model.AppLanguage
import com.example.model.CostTimeComparisonResult
import com.example.model.LineStatusInfo
import com.example.model.RouteGuidanceResult
import com.example.model.SavedTrip
import com.example.model.SignboardAnalysisResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SahayatriVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

sealed interface TripsUiState {
    data object Loading : TripsUiState
    data class Success(val trips: List<SavedTrip>) : TripsUiState
    data class Error(val message: String) : TripsUiState
}

enum class SahayatriTab(val titleEn: String, val titleMr: String, val titleHi: String) {
    ROUTER("Route AI", "मार्ग AI", "रूट AI"),
    SCANNER("Sign & QR", "बोर्ड / QR", "साइन / QR"),
    ESTIMATOR("Cost & Time", "खर्च व वेळ", "खर्च और समय");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.MARATHI -> titleMr
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }
}

class SahayatriViewModel(
    private val firestoreRepo: PuneMetroFirestoreRepository,
    private val geminiRepo: GeminiTransitRepository,
    val currentUserId: String,
    val userDisplayName: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(SahayatriTab.ROUTER)
    val selectedTab: StateFlow<SahayatriTab> = _selectedTab.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.MARATHI)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _handsFreeAutoSpeak = MutableStateFlow(true)
    val handsFreeAutoSpeak: StateFlow<Boolean> = _handsFreeAutoSpeak.asStateFlow()

    // Live / Simulated Line Status Dashboard
    private val _statusScenarioIdx = MutableStateFlow(0)
    private val _lineStatuses = MutableStateFlow(PuneMetroKnowledgeBase.defaultLineStatuses)
    val lineStatuses: StateFlow<List<LineStatusInfo>> = _lineStatuses.asStateFlow()

    // Tab 1: Multimodal Router
    private val _routerQuery = MutableStateFlow("")
    val routerQuery: StateFlow<String> = _routerQuery.asStateFlow()

    private val _routerState = MutableStateFlow<AiUiState<RouteGuidanceResult>>(AiUiState.Idle)
    val routerState: StateFlow<AiUiState<RouteGuidanceResult>> = _routerState.asStateFlow()

    private val _saveFeedback = MutableStateFlow<String?>(null)
    val saveFeedback: StateFlow<String?> = _saveFeedback.asStateFlow()

    // Tab 2: Visual Signboard / Map / QR Ticket Reader
    private val _selectedImage = MutableStateFlow<Bitmap?>(null)
    val selectedImage: StateFlow<Bitmap?> = _selectedImage.asStateFlow()

    private val _visionQuestion = MutableStateFlow("")
    val visionQuestion: StateFlow<String> = _visionQuestion.asStateFlow()

    private val _visionState = MutableStateFlow<AiUiState<SignboardAnalysisResult>>(AiUiState.Idle)
    val visionState: StateFlow<AiUiState<SignboardAnalysisResult>> = _visionState.asStateFlow()

    // Tab 3: Smart Cost & Time Estimator
    private val _estimatorOrigin = MutableStateFlow("District Court")
    val estimatorOrigin: StateFlow<String> = _estimatorOrigin.asStateFlow()

    private val _estimatorDestination = MutableStateFlow("Hinjawadi Phase II Circle II (Infosys/Wipro)")
    val estimatorDestination: StateFlow<String> = _estimatorDestination.asStateFlow()

    private val _isPeakHour = MutableStateFlow(true)
    val isPeakHour: StateFlow<Boolean> = _isPeakHour.asStateFlow()

    private val _usesNcmcCard = MutableStateFlow(false)
    val usesNcmcCard: StateFlow<Boolean> = _usesNcmcCard.asStateFlow()

    private val _estimatorState = MutableStateFlow<AiUiState<CostTimeComparisonResult>>(AiUiState.Idle)
    val estimatorState: StateFlow<AiUiState<CostTimeComparisonResult>> = _estimatorState.asStateFlow()

    // Firestore Saved Trips with Two-Tier Flow Error Unwrapping
    val savedTripsState: StateFlow<TripsUiState> = firestoreRepo.observeSavedTrips(currentUserId)
        .map<List<SavedTrip>, TripsUiState> { TripsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing saved trips", rootError)
            emit(TripsUiState.Error(rootError.message ?: "Unable to load saved trips"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = TripsUiState.Loading
        )

    init {
        viewModelScope.launch {
            firestoreRepo.ensureOrUpdateProfile(
                displayName = userDisplayName,
                preferredLanguage = _language.value
            )
            firestoreRepo.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing user profile", firestoreError ?: error)
                }
                .collect { profile ->
                    if (profile != null) {
                        _language.value = AppLanguage.fromStored(profile.preferredLanguage)
                    }
                }
        }
    }

    fun selectTab(tab: SahayatriTab) {
        _selectedTab.value = tab
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        viewModelScope.launch {
            firestoreRepo.ensureOrUpdateProfile(
                displayName = userDisplayName,
                preferredLanguage = lang
            )
        }
    }

    fun toggleHandsFreeAutoSpeak() {
        _handsFreeAutoSpeak.value = !_handsFreeAutoSpeak.value
    }

    fun updateRouterQuery(query: String) {
        _routerQuery.value = query
    }

    fun clearSaveFeedback() {
        _saveFeedback.value = null
    }

    fun cycleSimulatedStatus() {
        val scenarios = PuneMetroKnowledgeBase.simulatedScenarios
        val next = (_statusScenarioIdx.value + 1) % scenarios.size
        _statusScenarioIdx.value = next
        _lineStatuses.value = scenarios[next]
    }

    fun resetLiveStatus() {
        _statusScenarioIdx.value = 0
        _lineStatuses.value = PuneMetroKnowledgeBase.defaultLineStatuses
    }

    fun submitTextRoute(
        queryOverride: String? = null,
        languageOverride: AppLanguage? = null,
        onAutoSpeak: ((String, AppLanguage) -> Unit)? = null
    ) {
        val effectiveLang = languageOverride ?: _language.value
        if (languageOverride != null && languageOverride != _language.value) {
            setLanguage(languageOverride)
        }
        val query = (queryOverride ?: _routerQuery.value).trim()
        if (query.isBlank()) return
        _routerQuery.value = query

        viewModelScope.launch {
            _routerState.value = AiUiState.Loading
            try {
                val result = geminiRepo.planRouteFromText(
                    query = query,
                    language = effectiveLang,
                    lineStatuses = _lineStatuses.value
                )
                _routerState.value = AiUiState.Success(result)
                if (_handsFreeAutoSpeak.value && onAutoSpeak != null) {
                    onAutoSpeak(buildRouteSpeechText(result), effectiveLang)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Route planning timed out", e)
                _routerState.value = AiUiState.Error("Route request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Route planning failed", e)
                _routerState.value = AiUiState.Error(e.localizedMessage ?: "Failed to plan route.")
            }
        }
    }

    fun submitAudioRoute(
        audioBytes: ByteArray,
        mimeType: String,
        onAutoSpeak: ((String, AppLanguage) -> Unit)? = null
    ) {
        val currentLang = _language.value
        viewModelScope.launch {
            _routerState.value = AiUiState.Loading
            try {
                val result = geminiRepo.planRouteFromAudio(
                    audioBytes = audioBytes,
                    mimeType = mimeType,
                    language = currentLang,
                    lineStatuses = _lineStatuses.value
                )
                _routerQuery.value = "${result.originLabel} → ${result.destinationLabel}"
                _routerState.value = AiUiState.Success(result)
                if (_handsFreeAutoSpeak.value && onAutoSpeak != null) {
                    onAutoSpeak(buildRouteSpeechText(result), currentLang)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio route planning timed out", e)
                _routerState.value = AiUiState.Error("Voice route request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio route planning failed", e)
                _routerState.value = AiUiState.Error(e.localizedMessage ?: "Failed to analyze voice query.")
            }
        }
    }

    fun buildRouteSpeechText(result: RouteGuidanceResult): String {
        return buildString {
            append(result.routeSummary)
            if (!result.closedStationAlert.isNullOrBlank()) {
                append(" ")
                append(result.closedStationAlert)
            }
            if (!result.interchangeAlert.isNullOrBlank()) {
                append(" ")
                append(result.interchangeAlert)
            }
            if (result.stepByStepInstructions.isNotEmpty()) {
                append(" ")
                append(result.stepByStepInstructions.joinToString(". "))
            }
        }.trim()
    }

    fun saveCurrentRoute(route: RouteGuidanceResult) {
        viewModelScope.launch {
            val lineSummary = route.metroLegs.joinToString(" → ") { "${it.line} Line" }
                .ifBlank { "Pune Metro" }
            val result = firestoreRepo.saveTrip(
                origin = route.originLabel,
                destination = route.destinationLabel,
                lineSummary = lineSummary,
                estimatedFareInr = route.totalEstimatedFareInr,
                estimatedMinutes = route.totalEstimatedMinutes,
                language = _language.value,
                notes = route.lastMile.exitGate
            )
            _saveFeedback.value = if (result.isSuccess) {
                "Route saved to your Sahayatri trips"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save trip"
            }
        }
    }

    fun deleteSavedTrip(tripId: String) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteTrip(tripId)
            if (result.isFailure) {
                _saveFeedback.value = result.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            }
        }
    }

    fun onImageSelected(bitmap: Bitmap) {
        _selectedImage.value = bitmap
        analyzeSelectedImage(bitmap)
    }

    fun updateVisionQuestion(question: String) {
        _visionQuestion.value = question
    }

    fun analyzeSelectedImage(bitmapOverride: Bitmap? = null) {
        val bmp = bitmapOverride ?: _selectedImage.value ?: return
        val currentLang = _language.value
        val question = _visionQuestion.value.trim()
        viewModelScope.launch {
            _visionState.value = AiUiState.Loading
            try {
                val result = geminiRepo.analyzeTransitImage(
                    bitmap = bmp,
                    userQuestion = question,
                    language = currentLang,
                    lineStatuses = _lineStatuses.value
                )
                _visionState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vision analysis timed out", e)
                _visionState.value = AiUiState.Error("Image analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision analysis failed", e)
                _visionState.value = AiUiState.Error(e.localizedMessage ?: "Failed to read signboard/ticket.")
            }
        }
    }

    fun setEstimatorOrigin(station: String) {
        _estimatorOrigin.value = station
    }

    fun setEstimatorDestination(station: String) {
        _estimatorDestination.value = station
    }

    fun swapEstimatorStations() {
        val prevOrigin = _estimatorOrigin.value
        _estimatorOrigin.value = _estimatorDestination.value
        _estimatorDestination.value = prevOrigin
    }

    fun setPeakHour(peak: Boolean) {
        _isPeakHour.value = peak
    }

    fun setUsesNcmcCard(ncmc: Boolean) {
        _usesNcmcCard.value = ncmc
    }

    fun openEstimatorWithStations(origin: String, destination: String) {
        _estimatorOrigin.value = origin
        _estimatorDestination.value = destination
        _selectedTab.value = SahayatriTab.ESTIMATOR
        runCostEstimate()
    }

    fun runCostEstimate() {
        val origin = _estimatorOrigin.value.trim()
        val dest = _estimatorDestination.value.trim()
        if (origin.isBlank() || dest.isBlank()) return
        val currentLang = _language.value

        viewModelScope.launch {
            _estimatorState.value = AiUiState.Loading
            try {
                val result = geminiRepo.estimateCostAndTime(
                    origin = origin,
                    destination = dest,
                    isPeakHour = _isPeakHour.value,
                    usesNcmcCard = _usesNcmcCard.value,
                    language = currentLang,
                    lineStatuses = _lineStatuses.value
                )
                _estimatorState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Cost estimation timed out", e)
                _estimatorState.value = AiUiState.Error("Estimator timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cost estimation failed", e)
                _estimatorState.value = AiUiState.Error(e.localizedMessage ?: "Failed to calculate estimate.")
            }
        }
    }
}
