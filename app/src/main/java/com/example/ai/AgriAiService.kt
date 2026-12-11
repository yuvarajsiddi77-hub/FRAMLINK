package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AgriConstants
import com.example.data.model.BuyerRequirement
import com.example.data.model.CropListing
import com.example.data.model.MarketPriceRecord
import com.example.market.ForecastComputationResult
import com.example.market.PriceUnitConverter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import org.json.JSONObject

data class ParsedCropDraft(
    val cropName: String,
    val variety: String,
    val category: String,
    val quantity: Double,
    val quantityUnit: String,
    val pricePerUnit: Double,
    val priceUnit: String,
    val qualityGrade: String,
    val district: String,
    val town: String,
    val transportAvailable: Boolean,
    val description: String,
)

data class PhotoAssistResult(
    val suggestedCrop: String,
    val suggestedCategory: String,
    val suggestedGrade: String,
    val summary: String,
)

class AgriAiService {
    private companion object {
        const val TAG = "AgriAiService"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }

    private val cropDraftSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "cropName" to Schema.string(description = "Name of the crop in English (e.g., Sona Masoori Paddy, Red Chilli, Tomato)"),
                "variety" to Schema.string(description = "Variety or cultivar if mentioned, else Standard"),
                "category" to Schema.enumeration(
                    values = AgriConstants.LISTING_CATEGORIES,
                    description = "Closest agricultural category"
                ),
                "quantity" to Schema.double(description = "Numeric quantity available, positive number"),
                "quantityUnit" to Schema.enumeration(
                    values = AgriConstants.QUANTITY_UNITS,
                    description = "Unit for quantity"
                ),
                "pricePerUnit" to Schema.double(description = "Expected price in INR"),
                "priceUnit" to Schema.enumeration(
                    values = AgriConstants.PRICE_UNITS,
                    description = "Price unit (kg or quintal)"
                ),
                "qualityGrade" to Schema.enumeration(
                    values = AgriConstants.QUALITY_GRADES,
                    description = "Quality grade"
                ),
                "district" to Schema.string(description = "District name in English (e.g., Guntur, Warangal, Nizamabad, Chittoor)"),
                "town" to Schema.string(description = "Town or village name in English"),
                "transportAvailable" to Schema.boolean(description = "True if farmer mentions transport/delivery is available"),
                "description" to Schema.string(description = "Clear English marketplace description summarizing the Telugu/English input")
            ),
            optionalProperties = listOf("variety", "town")
        )
    }

    private val photoAssistSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "suggestedCrop" to Schema.string(description = "Identified crop name"),
                "suggestedCategory" to Schema.enumeration(values = AgriConstants.LISTING_CATEGORIES),
                "suggestedGrade" to Schema.enumeration(values = AgriConstants.QUALITY_GRADES),
                "summary" to Schema.string(description = "Short 1-2 sentence visual observation and buyer-friendly description")
            )
        )
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun structuredConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryVoiceParserModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(cropDraftSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackVoiceParserModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(cropDraftSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryPhotoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(photoAssistSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackPhotoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(photoAssistSchema, ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun parseTeluguOrEnglishVoiceToListing(spokenText: String): Result<ParsedCropDraft> {
        return try {
            val prompt = """
                You are an agricultural marketplace assistant for Indian crop sellers and buyers.
                Convert the following seller voice/text description (which may be in Telugu, Hindi, Tamil, Kannada, Marathi, another Indian language, or English)
                into structured crop listing fields in clear English.
                If quantity or price is missing, keep sensible positive defaults so the seller can review and edit before publishing.
                Seller input: "$spokenText"
            """.trimIndent()

            val jsonString = runWithFallback(primaryVoiceParserModel, fallbackVoiceParserModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response."))
            }
            val json = JSONObject(jsonString)
            Result.success(
                ParsedCropDraft(
                    cropName = json.optString("cropName", "Paddy").ifBlank { "Paddy" },
                    variety = json.optString("variety", "Standard").ifBlank { "Standard" },
                    category = json.optString("category", "Grains").takeIf { it in AgriConstants.LISTING_CATEGORIES } ?: "Grains",
                    quantity = json.optDouble("quantity", 10.0).coerceAtLeast(1.0),
                    quantityUnit = json.optString("quantityUnit", "quintals").takeIf { it in AgriConstants.QUANTITY_UNITS } ?: "quintals",
                    pricePerUnit = json.optDouble("pricePerUnit", 2200.0).coerceAtLeast(1.0),
                    priceUnit = json.optString("priceUnit", "quintal").takeIf { it in AgriConstants.PRICE_UNITS } ?: "quintal",
                    qualityGrade = json.optString("qualityGrade", "Grade A (Premium)").takeIf { it in AgriConstants.QUALITY_GRADES } ?: "Grade A (Premium)",
                    district = json.optString("district", "Guntur").ifBlank { "Guntur" },
                    town = json.optString("town", "").ifBlank { "Main Market" },
                    transportAvailable = json.optBoolean("transportAvailable", false),
                    description = json.optString("description", spokenText).ifBlank { spokenText }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice parsing failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeCropPhoto(bitmap: Bitmap): Result<PhotoAssistResult> {
        return try {
            val prompt = content {
                image(bitmap)
                text("Identify this agricultural crop, choose the closest marketplace category and visible quality grade, and write a concise 1-2 sentence buyer-facing observation.")
            }
            val jsonString = runWithFallback(primaryPhotoModel, fallbackPhotoModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty photo analysis."))
            }
            val json = JSONObject(jsonString)
            Result.success(
                PhotoAssistResult(
                    suggestedCrop = json.optString("suggestedCrop", "Crop Produce"),
                    suggestedCategory = json.optString("suggestedCategory", "Grains")
                        .takeIf { it in AgriConstants.LISTING_CATEGORIES } ?: "Grains",
                    suggestedGrade = json.optString("suggestedGrade", "Grade A (Premium)")
                        .takeIf { it in AgriConstants.QUALITY_GRADES } ?: "Grade A (Premium)",
                    summary = json.optString("summary", "Freshly harvested produce ready for buyer inspection.")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Photo assist failed", e)
            Result.failure(e)
        }
    }

    suspend fun explainSmartMatches(
        requirement: BuyerRequirement,
        topListings: List<CropListing>
    ): Result<String> {
        return try {
            val listingSummaries = topListings.take(4).joinToString("\n") {
                "- ${it.cropName} (${it.variety}) in ${it.town}, ${it.district}: ${it.quantity} ${it.quantityUnit} @ Rs ${it.pricePerUnit.toInt()}/${it.priceUnit}, ${it.qualityGrade}, transport=${it.transportAvailable}, status=${it.status}"
            }
            val prompt = """
                A buyer needs: ${requirement.requiredQuantity} ${requirement.quantityUnit} of ${requirement.cropName} in ${requirement.district} (max budget Rs ${requirement.maxPricePerUnit.toInt()}/${requirement.priceUnit}, grade ${requirement.preferredGrade}).
                Top matching seller listings:
                $listingSummaries
                Provide a crisp, helpful 3-bullet procurement recommendation highlighting best price/location fit and transport coordination tips. Keep it factual to the listings above.
            """.trimIndent()

            val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (text.isBlank()) Result.failure(IllegalStateException("Empty AI response"))
            else Result.success(text.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart match analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun explainMarketPrice(
        cropName: String,
        district: String,
        askingPricePerQuintal: Double?,
        referenceRecords: List<MarketPriceRecord>,
        languageName: String = "English",
    ): Result<String> {
        return try {
            val recordsText = if (referenceRecords.isEmpty()) {
                "No mandi price records found for this filter."
            } else {
                referenceRecords.take(8).joinToString("\n") {
                    "- ${it.cropName} (${it.variety}) at ${it.mandi}, ${it.district}: Min Rs ${it.minPricePerQuintal.toInt()}, Modal Rs ${it.modalPricePerQuintal.toInt()}, Max Rs ${it.maxPricePerQuintal.toInt()} per quintal [Source: ${it.source}, Date: ${it.recordedDate}, SampleOnly=${it.sampleData}]"
                }
            }
            val prompt = """
                You are FarmLink's transparent Market Price Assistant.
                CRITICAL: Never invent or fabricate market prices. Rely ONLY on the records provided below, explicitly mention the source and date, and clarify if records are sample reference benchmarks vs official government records.
                Respond in simple, friendly $languageName.
                Query: Crop = $cropName, District = $district${askingPricePerQuintal?.let { ", Asking Price = Rs ${it.toInt()}/quintal" } ?: ""}.
                Records:
                $recordsText
                Write a clear 3-sentence guidance note for a seller or buyer.
            """.trimIndent()

            val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (text.isBlank()) Result.failure(IllegalStateException("Empty AI response"))
            else Result.success(text.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Market price insight failed", e)
            Result.failure(e)
        }
    }

    /**
     * Explains the output of [PriceForecastingEngine] in simple plain language in the user's preferred language.
     * STRICT GUARDRAIL: All numbers in the explanation MUST come solely from [forecast]; Gemini must never invent numerical prices.
     */
    suspend fun explainPriceForecast(
        forecast: ForecastComputationResult,
        displayUnit: String,
        languageName: String,
    ): Result<String> {
        return try {
            val latest = forecast.latestRecord
            val latestSummary = if (latest != null) {
                val modalConv = PriceUnitConverter.formatInr(
                    PriceUnitConverter.fromPerQuintal(latest.modalPricePerQuintal, displayUnit),
                    displayUnit
                )
                "Latest available rate: $modalConv at ${latest.mandi}, ${latest.district} on ${latest.recordedDate} (Source: ${latest.source}, Official=${!latest.sampleData})."
            } else {
                "No official or reference record available for this commodity/location yet."
            }

            val forecastSummary = if (forecast.hasSufficientData) {
                val minC = PriceUnitConverter.formatInr(PriceUnitConverter.fromPerQuintal(forecast.predictedMinPerQuintal, displayUnit), displayUnit)
                val modalC = PriceUnitConverter.formatInr(PriceUnitConverter.fromPerQuintal(forecast.predictedModalPerQuintal, displayUnit), displayUnit)
                val maxC = PriceUnitConverter.formatInr(PriceUnitConverter.fromPerQuintal(forecast.predictedMaxPerQuintal, displayUnit), displayUnit)
                "Statistical forecast (${forecast.modelVersion}) for ${forecast.targetDate}: Estimated range $minC to $maxC (expected modal $modalC). Trend: ${forecast.trendDirection}. Confidence: ${forecast.confidenceLevel} based on ${forecast.dataPointsUsed} historical points."
            } else {
                "Forecast status: Insufficient Data (${forecast.dataPointsUsed} historical trading days available; at least ${com.example.market.PriceForecastingEngine.MIN_REQUIRED_POINTS} needed). Do NOT guess or invent any future price numbers."
            }

            val comparisonsText = if (forecast.marketComparisons.isEmpty()) {
                "No cross-market comparison records."
            } else {
                forecast.marketComparisons.take(4).joinToString("; ") {
                    "${it.mandi} (${it.district}): ${PriceUnitConverter.formatInr(PriceUnitConverter.fromPerQuintal(it.latestModalPerQuintal, displayUnit), displayUnit)}"
                }
            }

            val prompt = """
                You are FarmLink's Market Price Intelligence explainer.
                STRICT RULE: Do NOT invent any prices, percentages, or dates. Only explain the verified statistical outputs below in simple, practical $languageName for a crop seller or buyer.
                Commodity: ${forecast.commodityName} | Region: ${forecast.locationLabel}
                $latestSummary
                $forecastSummary
                Factors: ${forecast.factors.joinToString(" ")}
                Market comparison: $comparisonsText
                Provide a short, clear 3-4 sentence summary covering current rate, trend/forecast (or why data is insufficient), market comparison, and confidence level.
            """.trimIndent()

            val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (text.isBlank()) Result.failure(IllegalStateException("Empty AI response"))
            else Result.success(text.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Forecast explanation failed", e)
            Result.failure(e)
        }
    }
}
