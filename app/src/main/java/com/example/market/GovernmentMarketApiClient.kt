package com.example.market

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.MarketPriceRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class GovtSourceHealth(
    val sourceName: String,
    val url: String,
    val reachable: Boolean,
    val note: String,
)

data class MarketSyncFetchResult(
    val records: List<MarketPriceRecord>,
    val duplicatesSkipped: Int,
    val invalidSkipped: Int,
    val syncStatus: String, // SUCCESS, PARTIAL, FAILED, KEY_MISSING
    val sourceName: String,
    val errorMessage: String,
    val sourceHealthList: List<GovtSourceHealth>,
)

/**
 * Official Indian Government Market Data Client:
 * 1. Government Open Data Platform (data.gov.in) AGMARKNET OGD API resource 9ef84268-d588-465a-a308-a864a43d0070
 * 2. AGMARKNET portal status verification (https://agmarknet.gov.in/)
 * 3. Dept of Consumer Affairs Price Monitoring portal status verification (https://fcainfoweb.nic.in/)
 *
 * Strictly obeys non-scraping terms and never invents official prices.
 */
class GovernmentMarketApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "GovtMarketApiClient"
        const val DATA_GOV_IN_AGMARKNET_ENDPOINT =
            "https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070"
        const val AGMARKNET_URL = "https://agmarknet.gov.in/"
        const val FCA_URL = "https://fcainfoweb.nic.in/"
        const val SOURCE_OGD_AGMARKNET = "AGMARKNET via data.gov.in (Official OGD API)"

        private const val MIN_MANUAL_COOLDOWN_MS = 10_000L
        @Volatile
        private var lastRequestTimestampMs: Long = 0L

        fun isApiKeyConfigured(): Boolean {
            val key = BuildConfig.DATA_GOV_IN_API_KEY.trim()
            return key.isNotEmpty() &&
                !key.equals("MY_DATA_GOV_IN_API_KEY", ignoreCase = true) &&
                !key.startsWith("PLACEHOLDER", ignoreCase = true)
        }

        fun buildDeterministicId(
            commodity: String,
            variety: String,
            state: String,
            district: String,
            mandi: String,
            isoDate: String
        ): String {
            val raw = listOf(commodity, variety, state, district, mandi, isoDate)
                .joinToString("|") { it.lowercase(Locale.US).trim() }
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
            return "ogd_$hex"
        }

        fun validateAndNormalizeRecord(
            commodity: String,
            variety: String,
            state: String,
            district: String,
            mandi: String,
            minPrice: Double?,
            maxPrice: Double?,
            modalPrice: Double?,
            arrivalTonnes: Double?,
            rawDate: String,
            source: String = SOURCE_OGD_AGMARKNET,
        ): MarketPriceRecord? {
            val cleanCrop = commodity.trim().take(80)
            val cleanState = state.trim().take(60)
            val cleanDistrict = district.trim().take(60)
            val cleanMandi = mandi.trim().take(80)
            val cleanVariety = variety.trim().ifBlank { "Standard" }.take(80)
            val isoDate = PriceForecastingEngine.normalizeToIsoDate(rawDate)

            if (cleanCrop.length < 2 || cleanDistrict.length < 2 || cleanMandi.length < 2) return null
            if (PriceForecastingEngine.parseDateToEpochDay(isoDate) == null) return null

            val minP = minPrice ?: return null
            val modalP = modalPrice ?: return null
            val maxP = maxPrice ?: modalP

            if (minP <= 0.0 || modalP <= 0.0 || maxP < minP || maxP > 1_000_000.0) return null

            val docId = buildDeterministicId(cleanCrop, cleanVariety, cleanState, cleanDistrict, cleanMandi, isoDate)
            return MarketPriceRecord(
                id = docId,
                cropName = cleanCrop,
                variety = cleanVariety,
                state = cleanState.ifBlank { "India" },
                mandi = cleanMandi,
                district = cleanDistrict,
                minPricePerQuintal = minP,
                maxPricePerQuintal = maxP,
                modalPricePerQuintal = modalP,
                priceUnit = "quintal",
                arrivalTonnes = arrivalTonnes?.takeIf { it >= 0.0 },
                source = source,
                recordedDate = isoDate,
                scope = "official",
                sampleData = false
            )
        }
    }

    suspend fun syncLatestOfficialPrices(
        preferredState: String?,
        preferredCommodity: String?,
        enforceRateLimit: Boolean = true,
    ): MarketSyncFetchResult = withContext(Dispatchers.IO) {
        val healthChecks = listOf(
            checkPortalReachability("AGMARKNET Portal", AGMARKNET_URL, "Official Directorate of Marketing & Inspection portal"),
            checkPortalReachability("Consumer Affairs PMS", FCA_URL, "Dept of Consumer Affairs Retail/Wholesale Price Monitoring (no open public JSON feed; status-checked without scraping)")
        )

        if (!isApiKeyConfigured()) {
            return@withContext MarketSyncFetchResult(
                records = emptyList(),
                duplicatesSkipped = 0,
                invalidSkipped = 0,
                syncStatus = "KEY_MISSING",
                sourceName = SOURCE_OGD_AGMARKNET,
                errorMessage = "DATA_GOV_IN_API_KEY is not configured in Secrets. Add your official data.gov.in API key to enable live AGMARKNET mandi price sync.",
                sourceHealthList = listOf(
                    GovtSourceHealth(
                        sourceName = "data.gov.in OGD API",
                        url = DATA_GOV_IN_AGMARKNET_ENDPOINT,
                        reachable = false,
                        note = "API key required (DATA_GOV_IN_API_KEY not configured)"
                    )
                ) + healthChecks
            )
        }

        if (enforceRateLimit) {
            val now = System.currentTimeMillis()
            val elapsed = now - lastRequestTimestampMs
            if (elapsed < MIN_MANUAL_COOLDOWN_MS) {
                return@withContext MarketSyncFetchResult(
                    records = emptyList(),
                    duplicatesSkipped = 0,
                    invalidSkipped = 0,
                    syncStatus = "PARTIAL",
                    sourceName = SOURCE_OGD_AGMARKNET,
                    errorMessage = "Rate limit protection: please wait ${(MIN_MANUAL_COOLDOWN_MS - elapsed) / 1000 + 1}s before requesting again.",
                    sourceHealthList = healthChecks
                )
            }
        }
        lastRequestTimestampMs = System.currentTimeMillis()

        val apiKey = BuildConfig.DATA_GOV_IN_API_KEY.trim()
        val fetched = LinkedHashMap<String, MarketPriceRecord>()
        var dupCount = 0
        var invalidCount = 0
        val errors = mutableListOf<String>()

        // Fetch targeted state batch first (if provided), then broad national batch for cross-market comparisons
        val requestsToRun = buildList {
            if (!preferredState.isNullOrBlank() && !preferredState.equals("All States", ignoreCase = true)) {
                add(preferredState to preferredCommodity?.takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) })
            }
            add(null to null)
        }

        for ((stateFilter, commodityFilter) in requestsToRun) {
            val urlBuilder = DATA_GOV_IN_AGMARKNET_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("api-key", apiKey)
                .addQueryParameter("format", "json")
                .addQueryParameter("limit", "100")
            if (!stateFilter.isNullOrBlank()) {
                urlBuilder.addQueryParameter("filters[state]", stateFilter)
            }
            if (!commodityFilter.isNullOrBlank()) {
                urlBuilder.addQueryParameter("filters[commodity]", commodityFilter)
            }

            val bodyResult = executeWithRetry(urlBuilder.build().toString())
            bodyResult.onSuccess { jsonBody ->
                val parsed = parseOgdResponse(jsonBody)
                for (candidate in parsed.validRecords) {
                    if (fetched.containsKey(candidate.id)) {
                        dupCount++
                    } else {
                        fetched[candidate.id] = candidate
                    }
                }
                invalidCount += parsed.invalidCount
                if (parsed.apiMessage != null && parsed.validRecords.isEmpty()) {
                    errors += parsed.apiMessage
                }
            }.onFailure { err ->
                errors += (err.message ?: "Network failure")
            }
        }

        val ogdHealth = GovtSourceHealth(
            sourceName = "data.gov.in OGD API",
            url = DATA_GOV_IN_AGMARKNET_ENDPOINT,
            reachable = errors.isEmpty() || fetched.isNotEmpty(),
            note = if (fetched.isNotEmpty()) "${fetched.size} validated official records retrieved"
            else errors.firstOrNull() ?: "No records returned for current query"
        )

        val status = when {
            fetched.isNotEmpty() && errors.isEmpty() -> "SUCCESS"
            fetched.isNotEmpty() -> "PARTIAL"
            else -> "FAILED"
        }

        MarketSyncFetchResult(
            records = fetched.values.toList(),
            duplicatesSkipped = dupCount,
            invalidSkipped = invalidCount,
            syncStatus = status,
            sourceName = SOURCE_OGD_AGMARKNET,
            errorMessage = errors.distinct().joinToString("; "),
            sourceHealthList = listOf(ogdHealth) + healthChecks
        )
    }

    private suspend fun executeWithRetry(url: String, maxAttempts: Int = 3): Result<String> {
        var backoffMs = 1200L
        var lastError: Exception? = null
        repeat(maxAttempts) { attempt ->
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "FarmLink-Android/1.0")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val code = response.code
                    val body = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        return Result.success(body)
                    }
                    if (code in listOf(401, 403)) {
                        return Result.failure(IllegalStateException("Authorization failed (HTTP $code). Verify DATA_GOV_IN_API_KEY in AI Studio Secrets."))
                    }
                    lastError = IOException("HTTP $code from data.gov.in")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Attempt ${attempt + 1} failed: ${e.message}")
                lastError = e
            }
            if (attempt < maxAttempts - 1) {
                delay(backoffMs)
                backoffMs *= 2
            }
        }
        return Result.failure(lastError ?: IOException("Unable to reach government market API."))
    }

    private fun checkPortalReachability(name: String, url: String, description: String): GovtSourceHealth {
        return try {
            val req = Request.Builder().url(url).head().header("User-Agent", "FarmLink-Android/1.0").build()
            httpClient.newCall(req).execute().use { resp ->
                GovtSourceHealth(
                    sourceName = name,
                    url = url,
                    reachable = resp.code in 200..399,
                    note = "$description (HTTP ${resp.code})"
                )
            }
        } catch (e: Exception) {
            GovtSourceHealth(
                sourceName = name,
                url = url,
                reachable = false,
                note = "$description (Offline / unreachable: ${e.message?.take(60) ?: "network unavailable"})"
            )
        }
    }

    private data class ParsedOgdBatch(
        val validRecords: List<MarketPriceRecord>,
        val invalidCount: Int,
        val apiMessage: String?
    )

    private fun parseOgdResponse(jsonBody: String): ParsedOgdBatch {
        return runCatching {
            val root = JSONObject(jsonBody)
            val status = root.optString("status")
            val message = root.optString("message").takeIf { it.isNotBlank() }
            if (status.equals("error", ignoreCase = true)) {
                return ParsedOgdBatch(emptyList(), 0, message ?: "API returned error status")
            }
            val arr = root.optJSONArray("records") ?: return ParsedOgdBatch(emptyList(), 0, message)
            val valid = mutableListOf<MarketPriceRecord>()
            var invalid = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val record = validateAndNormalizeRecord(
                    commodity = obj.optString("commodity"),
                    variety = obj.optString("variety", "Standard"),
                    state = obj.optString("state"),
                    district = obj.optString("district"),
                    mandi = obj.optString("market"),
                    minPrice = obj.optString("min_price").toDoubleOrNull(),
                    maxPrice = obj.optString("max_price").toDoubleOrNull(),
                    modalPrice = obj.optString("modal_price").toDoubleOrNull(),
                    arrivalTonnes = obj.optString("arrivals_in_qtl").toDoubleOrNull()?.div(10.0)
                        ?: obj.optString("arrival").toDoubleOrNull(),
                    rawDate = obj.optString("arrival_date")
                )
                if (record != null) valid += record else invalid++
            }
            ParsedOgdBatch(valid, invalid, message)
        }.getOrElse { err ->
            ParsedOgdBatch(emptyList(), 1, err.localizedMessage)
        }
    }
}
