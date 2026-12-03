package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AppLanguage
import com.example.model.CostTimeComparisonResult
import com.example.model.EstimatorOption
import com.example.model.LastMileMatch
import com.example.model.LineStatusInfo
import com.example.model.MetroLeg
import com.example.model.RouteGuidanceResult
import com.example.model.SignboardAnalysisResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTransitRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiTransitRepository {

    private val routeSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "originLabel" to Schema.string("Starting station or area"),
                "destinationLabel" to Schema.string("Target destination station or IT hub"),
                "routeSummary" to Schema.string("Concise 1-2 sentence commuter summary in the requested language"),
                "closedStationAlert" to Schema.string(
                    description = "Warning if user requested one of the 6 closed Pink Line 3 stations, naming the nearest active station; empty string if none",
                    nullable = true
                ),
                "interchangeAlert" to Schema.string(
                    description = "District Court footbridge & separate QR ticket / One Pune NCMC Card warning if transferring between Pink Line 3 and Purple/Aqua lines; empty string if no cross-operator transfer",
                    nullable = true
                ),
                "metroLegs" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "line" to Schema.string("Must be Purple, Aqua, or Pink"),
                            "boardingStation" to Schema.string("Exact boarding station"),
                            "alightingStation" to Schema.string("Exact alighting station"),
                            "direction" to Schema.string("Train direction terminus, e.g. Towards District Court or Towards Maan"),
                            "estimatedMinutes" to Schema.integer("Ride time in minutes"),
                            "fareInr" to Schema.integer("Metro ticket fare in INR for this leg"),
                            "notes" to Schema.string("Helpful boarding or platform tip in requested language")
                        )
                    ),
                    description = "Ordered metro legs for this journey"
                ),
                "lastMile" to Schema.obj(
                    properties = mapOf(
                        "exitGate" to Schema.string("Recommended Exit Gate (e.g. Gate A, Gate B, Footbridge)"),
                        "pmpmlBusRoutes" to Schema.string("Connecting PMPML Metro Feeder bus numbers, fare, and frequency"),
                        "sharedAutoLocation" to Schema.string("Shared auto stand location and typical ₹15-₹30 fare"),
                        "walkingTip" to Schema.string("Short last-mile walking or signage tip in requested language")
                    )
                ),
                "totalEstimatedFareInr" to Schema.integer("Total estimated journey cost including metro + feeder/shared auto in INR"),
                "totalEstimatedMinutes" to Schema.integer("Total door-to-door estimated travel time in minutes"),
                "stepByStepInstructions" to Schema.array(
                    items = Schema.string(),
                    description = "Clear numbered commuter instructions in the requested language, suitable for Read Aloud"
                )
            ),
            optionalProperties = listOf("closedStationAlert", "interchangeAlert")
        )
    }

    private val signboardSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "detectedType" to Schema.string("One of: Exit Signboard, Route Map, Fare Chart, QR Ticket, Station Notice"),
                "stationOrLine" to Schema.string("Identified Pune Metro station name and line color"),
                "currentPlatformOrGate" to Schema.string("Detected platform, concourse, exit gate, or ticket validity details"),
                "simpleExplanation" to Schema.string("Simple explanation of what the image means in the requested language"),
                "nextActionGuidance" to Schema.array(
                    items = Schema.string(),
                    description = "Clear next steps for the commuter (exit gate, footbridge transfer, or feeder bus)"
                ),
                "connectingFeeders" to Schema.string("Relevant PMPML feeder bus routes or shared auto guidance near this sign/station")
            )
        )
    }

    private val estimatorSchema: Schema by lazy {
        val optionSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Option title in requested language"),
                "subtitle" to Schema.string("Short badge tagline e.g. Cheapest & Eco-friendly or Fastest Door-to-Door"),
                "metroFareInr" to Schema.integer("Combined Metro ticket fare in INR"),
                "lastMileFareInr" to Schema.integer("Last-mile feeder or auto fare in INR"),
                "totalFareInr" to Schema.integer("Total fare in INR"),
                "metroMinutes" to Schema.integer("In-train metro travel time in minutes"),
                "interchangeBufferMinutes" to Schema.integer("Station walk / interchange buffer in minutes"),
                "lastMileMinutes" to Schema.integer("Last-mile wait and ride minutes"),
                "totalMinutes" to Schema.integer("Total journey minutes"),
                "exitGateAndModeDetail" to Schema.string("Exact exit gate, bus number or auto stand details in requested language")
            )
        )
        Schema.obj(
            properties = mapOf(
                "origin" to Schema.string("Resolved origin station or locality"),
                "destination" to Schema.string("Resolved destination station or locality"),
                "closedStationWarning" to Schema.string(
                    description = "Warning & reroute if origin or destination is one of the 6 closed Pink Line 3 stations",
                    nullable = true
                ),
                "interchangeNotice" to Schema.string(
                    description = "District Court separate QR ticket / NCMC card rule if applicable",
                    nullable = true
                ),
                "optionABus" to optionSchema,
                "optionBAuto" to optionSchema,
                "recommendationSummary" to Schema.string("Practical recommendation comparing Option A vs Option B in requested language")
            ),
            optionalProperties = listOf("closedStationWarning", "interchangeNotice")
        )
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemPrompt: String
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        schema: Schema,
        systemPrompt: String,
        userContent: Content
    ): String {
        val primary = createStructuredModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            schema = schema,
            systemPrompt = systemPrompt
        )
        val fallback = createStructuredModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            schema = schema,
            systemPrompt = systemPrompt
        )

        suspend fun collectStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallback) }
        }
    }

    suspend fun planRouteFromText(
        query: String,
        language: AppLanguage,
        lineStatuses: List<LineStatusInfo>
    ): RouteGuidanceResult {
        val systemPrompt = PuneMetroKnowledgeBase.buildGroundedSystemPrompt(language, lineStatuses)
        val promptContent = content {
            text(
                "Commuter query: \"$query\"\n" +
                    "Provide the exact Pune Metro + last-mile route plan in ${language.aiPromptName}. " +
                    "Check carefully for any closed Pink Line 3 stations or District Court interchange."
            )
        }
        val jsonStr = streamJsonWithFallback(routeSchema, systemPrompt, promptContent)
        return parseRouteJson(jsonStr)
    }

    suspend fun planRouteFromAudio(
        audioBytes: ByteArray,
        mimeType: String,
        language: AppLanguage,
        lineStatuses: List<LineStatusInfo>
    ): RouteGuidanceResult {
        val systemPrompt = PuneMetroKnowledgeBase.buildGroundedSystemPrompt(language, lineStatuses)
        val promptContent = content {
            inlineData(audioBytes, mimeType)
            text(
                "Listen to the commuter's voice query (which may be in Marathi, Hindi, or English). " +
                    "Respond with the complete Pune Metro + last-mile route guidance in ${language.aiPromptName}. " +
                    "Check carefully for any closed Pink Line 3 stations or District Court interchange."
            )
        }
        val jsonStr = streamJsonWithFallback(routeSchema, systemPrompt, promptContent)
        return parseRouteJson(jsonStr)
    }

    suspend fun analyzeTransitImage(
        bitmap: Bitmap,
        userQuestion: String,
        language: AppLanguage,
        lineStatuses: List<LineStatusInfo>
    ): SignboardAnalysisResult {
        val scaledBitmap = scaleBitmapSafely(bitmap, maxDimension = 1400)
        val systemPrompt = PuneMetroKnowledgeBase.buildGroundedSystemPrompt(language, lineStatuses)
        val extraPrompt = if (userQuestion.isBlank()) {
            "Analyze this Pune Metro signboard, route map, fare chart, or QR ticket. Explain clearly what it indicates and guide the commuter."
        } else {
            "Analyze this Pune Metro signboard, route map, fare chart, or QR ticket and answer the commuter's question: \"$userQuestion\""
        }
        val promptContent = content {
            image(scaledBitmap)
            text("$extraPrompt Respond in ${language.aiPromptName}.")
        }
        val jsonStr = streamJsonWithFallback(signboardSchema, systemPrompt, promptContent)
        return parseSignboardJson(jsonStr)
    }

    suspend fun estimateCostAndTime(
        origin: String,
        destination: String,
        isPeakHour: Boolean,
        usesNcmcCard: Boolean,
        language: AppLanguage,
        lineStatuses: List<LineStatusInfo>
    ): CostTimeComparisonResult {
        val systemPrompt = PuneMetroKnowledgeBase.buildGroundedSystemPrompt(language, lineStatuses)
        val peakNote = if (isPeakHour) "Peak hour (5.5-7 min headway)" else "Off-peak hour (10-12 min headway)"
        val cardNote = if (usesNcmcCard) "Commuter uses One Pune NCMC Card (still requires separate gate tap at District Court Pink/Maha Metro interchange)" else "Commuter buys QR tickets (must buy separate QR ticket at District Court for Pink Line 3 vs Purple/Aqua)"
        val promptContent = content {
            text(
                "Compare Option A (Metro + PMPML Feeder Bus) vs Option B (Metro + Shared/Direct Auto) " +
                    "from \"$origin\" to \"$destination\". Condition: $peakNote. Ticketing: $cardNote. " +
                    "Write all descriptive text in ${language.aiPromptName}."
            )
        }
        val jsonStr = streamJsonWithFallback(estimatorSchema, systemPrompt, promptContent)
        return parseEstimatorJson(jsonStr)
    }

    private fun parseRouteJson(raw: String): RouteGuidanceResult {
        val json = JSONObject(raw)
        val legsJson = json.optJSONArray("metroLegs") ?: JSONArray()
        val legs = (0 until legsJson.length()).map { i ->
            val obj = legsJson.getJSONObject(i)
            MetroLeg(
                line = obj.optString("line", "Pink"),
                boardingStation = obj.optString("boardingStation", ""),
                alightingStation = obj.optString("alightingStation", ""),
                direction = obj.optString("direction", ""),
                estimatedMinutes = obj.optInt("estimatedMinutes", 15),
                fareInr = obj.optInt("fareInr", 25),
                notes = obj.optString("notes", "")
            )
        }
        val lastMileObj = json.optJSONObject("lastMile") ?: JSONObject()
        val stepsArr = json.optJSONArray("stepByStepInstructions") ?: JSONArray()
        val steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }

        return RouteGuidanceResult(
            originLabel = json.optString("originLabel", "Origin"),
            destinationLabel = json.optString("destinationLabel", "Destination"),
            routeSummary = json.optString("routeSummary", ""),
            closedStationAlert = json.optString("closedStationAlert").takeIf { it.isNotBlank() && it != "null" },
            interchangeAlert = json.optString("interchangeAlert").takeIf { it.isNotBlank() && it != "null" },
            metroLegs = legs,
            lastMile = LastMileMatch(
                exitGate = lastMileObj.optString("exitGate", "Main Exit"),
                pmpmlBusRoutes = lastMileObj.optString("pmpmlBusRoutes", ""),
                sharedAutoLocation = lastMileObj.optString("sharedAutoLocation", ""),
                walkingTip = lastMileObj.optString("walkingTip", "")
            ),
            totalEstimatedFareInr = json.optInt("totalEstimatedFareInr", 0),
            totalEstimatedMinutes = json.optInt("totalEstimatedMinutes", 0),
            stepByStepInstructions = steps
        )
    }

    private fun parseSignboardJson(raw: String): SignboardAnalysisResult {
        val json = JSONObject(raw)
        val arr = json.optJSONArray("nextActionGuidance") ?: JSONArray()
        val steps = (0 until arr.length()).map { arr.getString(it) }
        return SignboardAnalysisResult(
            detectedType = json.optString("detectedType", "Signboard"),
            stationOrLine = json.optString("stationOrLine", "Pune Metro"),
            currentPlatformOrGate = json.optString("currentPlatformOrGate", ""),
            simpleExplanation = json.optString("simpleExplanation", ""),
            nextActionGuidance = steps,
            connectingFeeders = json.optString("connectingFeeders", "")
        )
    }

    private fun parseEstimatorJson(raw: String): CostTimeComparisonResult {
        val json = JSONObject(raw)
        fun parseOption(obj: JSONObject): EstimatorOption = EstimatorOption(
            title = obj.optString("title", ""),
            subtitle = obj.optString("subtitle", ""),
            metroFareInr = obj.optInt("metroFareInr", 0),
            lastMileFareInr = obj.optInt("lastMileFareInr", 0),
            totalFareInr = obj.optInt("totalFareInr", 0),
            metroMinutes = obj.optInt("metroMinutes", 0),
            interchangeBufferMinutes = obj.optInt("interchangeBufferMinutes", 0),
            lastMileMinutes = obj.optInt("lastMileMinutes", 0),
            totalMinutes = obj.optInt("totalMinutes", 0),
            exitGateAndModeDetail = obj.optString("exitGateAndModeDetail", "")
        )
        return CostTimeComparisonResult(
            origin = json.optString("origin", ""),
            destination = json.optString("destination", ""),
            closedStationWarning = json.optString("closedStationWarning").takeIf { it.isNotBlank() && it != "null" },
            interchangeNotice = json.optString("interchangeNotice").takeIf { it.isNotBlank() && it != "null" },
            optionABus = parseOption(json.getJSONObject("optionABus")),
            optionBAuto = parseOption(json.getJSONObject("optionBAuto")),
            recommendationSummary = json.optString("recommendationSummary", "")
        )
    }

    private fun scaleBitmapSafely(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
