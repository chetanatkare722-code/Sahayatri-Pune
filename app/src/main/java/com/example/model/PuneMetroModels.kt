package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(
    val shortLabel: String,
    val nativeLabel: String,
    val localeTag: String,
    val aiPromptName: String
) {
    MARATHI(
        shortLabel = "मराठी",
        nativeLabel = "मराठी (Marathi)",
        localeTag = "mr-IN",
        aiPromptName = "Marathi (मराठी, clear conversational Devanagari script)"
    ),
    HINDI(
        shortLabel = "हिंदी",
        nativeLabel = "हिंदी (Hindi)",
        localeTag = "hi-IN",
        aiPromptName = "Hindi (हिंदी, clear conversational Devanagari script)"
    ),
    ENGLISH(
        shortLabel = "English",
        nativeLabel = "English",
        localeTag = "en-IN",
        aiPromptName = "English (clear Indian commuter English)"
    );

    companion object {
        fun fromStored(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: MARATHI
    }
}

enum class MetroLine(
    val title: String,
    val corridor: String,
    val operatorName: String
) {
    PURPLE("Purple Line", "PCMC – Swargate", "Maha Metro"),
    AQUA("Aqua Line", "Vanaz – Ramwadi", "Maha Metro"),
    PINK("Pink Line 3", "Maan – District Court", "PITCMRL")
}

enum class LineOperationalStatus(val label: String) {
    OPERATIONAL("Operational"),
    DELAYED("Delayed"),
    MAINTENANCE("Maintenance")
}

data class LineStatusInfo(
    val line: MetroLine,
    val status: LineOperationalStatus,
    val headline: String,
    val detail: String,
    val headwayMinutes: String,
    val lastUpdatedText: String,
    val isSimulated: Boolean = false
)

data class MetroLeg(
    val line: String,
    val boardingStation: String,
    val alightingStation: String,
    val direction: String,
    val estimatedMinutes: Int,
    val fareInr: Int,
    val notes: String
)

data class LastMileMatch(
    val exitGate: String,
    val pmpmlBusRoutes: String,
    val sharedAutoLocation: String,
    val walkingTip: String
)

data class RouteGuidanceResult(
    val originLabel: String,
    val destinationLabel: String,
    val routeSummary: String,
    val closedStationAlert: String?,
    val interchangeAlert: String?,
    val metroLegs: List<MetroLeg>,
    val lastMile: LastMileMatch,
    val totalEstimatedFareInr: Int,
    val totalEstimatedMinutes: Int,
    val stepByStepInstructions: List<String>
)

data class SignboardAnalysisResult(
    val detectedType: String,
    val stationOrLine: String,
    val currentPlatformOrGate: String,
    val simpleExplanation: String,
    val nextActionGuidance: List<String>,
    val connectingFeeders: String
)

data class EstimatorOption(
    val title: String,
    val subtitle: String,
    val metroFareInr: Int,
    val lastMileFareInr: Int,
    val totalFareInr: Int,
    val metroMinutes: Int,
    val interchangeBufferMinutes: Int,
    val lastMileMinutes: Int,
    val totalMinutes: Int,
    val exitGateAndModeDetail: String
)

data class CostTimeComparisonResult(
    val origin: String,
    val destination: String,
    val closedStationWarning: String?,
    val interchangeNotice: String?,
    val optionABus: EstimatorOption,
    val optionBAuto: EstimatorOption,
    val recommendationSummary: String
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = AppLanguage.MARATHI.name,
    val homeStation: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedTrip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val origin: String = "",
    val destination: String = "",
    val lineSummary: String = "",
    val estimatedFareInr: Long = 0L,
    val estimatedMinutes: Long = 0L,
    val languageCode: String = AppLanguage.MARATHI.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
