package com.example.market

import com.example.data.model.AgriConstants
import com.example.data.model.MarketPriceRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class HistoricalPricePoint(
    val date: String,
    val epochDay: Long,
    val minPricePerQuintal: Double,
    val modalPricePerQuintal: Double,
    val maxPricePerQuintal: Double,
    val arrivalTonnes: Double?,
    val mandi: String,
    val source: String,
    val isOfficial: Boolean,
)

data class ForecastSeriesPoint(
    val date: String,
    val predictedModalPerQuintal: Double,
    val predictedMinPerQuintal: Double,
    val predictedMaxPerQuintal: Double,
)

data class MarketComparisonEntry(
    val mandi: String,
    val district: String,
    val state: String,
    val latestModalPerQuintal: Double,
    val minPerQuintal: Double,
    val maxPerQuintal: Double,
    val recordedDate: String,
    val source: String,
    val isOfficial: Boolean,
)

data class ForecastComputationResult(
    val commodityName: String,
    val locationLabel: String,
    val targetDate: String,
    val hasSufficientData: Boolean,
    val dataPointsUsed: Int,
    val officialPointsCount: Int,
    val sampleReferencePointsCount: Int,
    val latestRecord: MarketPriceRecord?,
    val previousModalPerQuintal: Double?,
    val recentChangePercent: Double?,
    val historicalSeries: List<HistoricalPricePoint>,
    val forecastSeries: List<ForecastSeriesPoint>,
    val predictedMinPerQuintal: Double,
    val predictedModalPerQuintal: Double,
    val predictedMaxPerQuintal: Double,
    val confidenceLevel: String, // High, Medium, Low, Insufficient Data
    val validationMapePercent: Double?,
    val modelVersion: String,
    val trendDirection: String, // Rising, Stable, Softening, Insufficient Data
    val factors: List<String>,
    val marketComparisons: List<MarketComparisonEntry>,
)

/**
 * Deterministic statistical agricultural market forecasting engine.
 * Combines Exponentially Weighted Moving Average (EWMA), damped OLS linear regression,
 * arrival volume pressure adjustments, and walk-forward validation.
 * Never fabricates numerical predictions when historical observations are insufficient (< 4 dated points).
 */
object PriceForecastingEngine {
    const val MODEL_VERSION = "FarmLink-EWMA-OLS-v1.0"
    const val MIN_REQUIRED_POINTS = 4

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }

    fun parseDateToEpochDay(raw: String): Long? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val patterns = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd")
        for (pattern in patterns) {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = runCatching { sdf.parse(cleaned) }.getOrNull()
            if (parsed != null) {
                return parsed.time / 86_400_000L
            }
        }
        return null
    }

    fun normalizeToIsoDate(raw: String): String {
        val epochDay = parseDateToEpochDay(raw) ?: return raw.trim()
        val cal = Calendar.getInstance().apply { timeInMillis = epochDay * 86_400_000L }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun addDaysIso(baseIso: String, daysToAdd: Int): String {
        val baseEpoch = parseDateToEpochDay(baseIso) ?: (System.currentTimeMillis() / 86_400_000L)
        val targetMillis = (baseEpoch + daysToAdd) * 86_400_000L
        return synchronized(isoDateFormat) {
            isoDateFormat.format(java.util.Date(targetMillis))
        }
    }

    fun todayIso(): String {
        return synchronized(isoDateFormat) {
            isoDateFormat.format(java.util.Date())
        }
    }

    fun matchesCommodity(recordCrop: String, selectedCrop: String): Boolean {
        if (selectedCrop.isBlank() || selectedCrop.equals("All", ignoreCase = true)) return true
        val normRecord = recordCrop.lowercase(Locale.US).trim()
        val normQuery = selectedCrop.lowercase(Locale.US).trim()
        if (normRecord.contains(normQuery) || normQuery.contains(normRecord)) return true
        val tokens = normQuery.split(" ", "(", ")", ",", "-").filter { it.length >= 3 }
        if (tokens.any { normRecord.contains(it) }) return true

        // Check multilingual aliases
        for ((canonical, aliases) in AgriConstants.CROP_SEARCH_ALIASES) {
            val queryMatchesCanonical = normQuery.contains(canonical) || aliases.any { normQuery.contains(it.lowercase(Locale.US)) }
            val recordMatchesCanonical = normRecord.contains(canonical) || aliases.any { normRecord.contains(it.lowercase(Locale.US)) }
            if (queryMatchesCanonical && recordMatchesCanonical) return true
        }
        return false
    }

    fun computeForecast(
        allRecords: List<MarketPriceRecord>,
        commodity: String,
        state: String?,
        district: String?,
        mandi: String?,
        targetDate: String,
        includeSampleReferenceInFallback: Boolean = false,
    ): ForecastComputationResult {
        val commodityMatches = allRecords.filter { matchesCommodity(it.cropName, commodity) }
        val officialMatches = commodityMatches.filter { !it.sampleData && it.scope == "official" }
        val pool = when {
            officialMatches.isNotEmpty() -> officialMatches
            includeSampleReferenceInFallback -> commodityMatches
            else -> emptyList()
        }

        val locationFiltered = pool.filter { rec ->
            val okState = state.isNullOrBlank() || state.equals("All States", ignoreCase = true) ||
                rec.state.equals(state, ignoreCase = true)
            val okDistrict = district.isNullOrBlank() || district.equals("All Districts", ignoreCase = true) ||
                rec.district.equals(district, ignoreCase = true)
            val okMandi = mandi.isNullOrBlank() || mandi.equals("All Mandis", ignoreCase = true) ||
                rec.mandi.equals(mandi, ignoreCase = true)
            okState && okDistrict && okMandi
        }.ifEmpty {
            // Fall back to district/state/all-India matching for the same commodity if narrow mandi filter has 0 records
            pool.filter { rec ->
                state.isNullOrBlank() || state.equals("All States", ignoreCase = true) ||
                    rec.state.equals(state, ignoreCase = true)
            }.ifEmpty { pool }
        }

        // Cross-market comparison uses latest record per mandi within commodity pool
        val comparisons = pool
            .groupBy { "${it.mandi}|${it.district}|${it.state}" }
            .values
            .mapNotNull { group ->
                val latest = group.maxByOrNull { parseDateToEpochDay(it.recordedDate) ?: 0L } ?: return@mapNotNull null
                MarketComparisonEntry(
                    mandi = latest.mandi,
                    district = latest.district,
                    state = latest.state,
                    latestModalPerQuintal = latest.modalPricePerQuintal,
                    minPerQuintal = latest.minPricePerQuintal,
                    maxPerQuintal = latest.maxPricePerQuintal,
                    recordedDate = normalizeToIsoDate(latest.recordedDate),
                    source = latest.source,
                    isOfficial = !latest.sampleData && latest.scope == "official"
                )
            }
            .sortedByDescending { it.latestModalPerQuintal }

        // Aggregate daily time series
        val dailySeries = locationFiltered
            .mapNotNull { rec ->
                val day = parseDateToEpochDay(rec.recordedDate) ?: return@mapNotNull null
                Triple(day, normalizeToIsoDate(rec.recordedDate), rec)
            }
            .groupBy { it.first }
            .entries
            .sortedBy { it.key }
            .map { (day, entries) ->
                val recs = entries.map { it.third }
                val avgModal = recs.map { it.modalPricePerQuintal }.average()
                val minP = recs.minOf { it.minPricePerQuintal }
                val maxP = recs.maxOf { it.maxPricePerQuintal }
                val arrivalSum = recs.mapNotNull { it.arrivalTonnes }.takeIf { it.isNotEmpty() }?.sum()
                val rep = recs.first()
                HistoricalPricePoint(
                    date = entries.first().second,
                    epochDay = day,
                    minPricePerQuintal = minP,
                    modalPricePerQuintal = avgModal,
                    maxPricePerQuintal = maxP,
                    arrivalTonnes = arrivalSum,
                    mandi = rep.mandi,
                    source = rep.source,
                    isOfficial = recs.all { !it.sampleData && it.scope == "official" }
                )
            }

        val latestRecord = locationFiltered.maxByOrNull { parseDateToEpochDay(it.recordedDate) ?: 0L }
            ?: commodityMatches.maxByOrNull { parseDateToEpochDay(it.recordedDate) ?: 0L }

        val locLabel = listOfNotNull(
            mandi?.takeIf { it.isNotBlank() && !it.equals("All Mandis", ignoreCase = true) },
            district?.takeIf { it.isNotBlank() && !it.equals("All Districts", ignoreCase = true) },
            state?.takeIf { it.isNotBlank() && !it.equals("All States", ignoreCase = true) }
        ).joinToString(", ").ifBlank { "All India Markets" }

        val prevModal = if (dailySeries.size >= 2) dailySeries[dailySeries.size - 2].modalPricePerQuintal else null
        val recentChangePct = if (prevModal != null && prevModal > 0.0 && dailySeries.isNotEmpty()) {
            ((dailySeries.last().modalPricePerQuintal - prevModal) / prevModal) * 100.0
        } else null

        if (dailySeries.size < MIN_REQUIRED_POINTS) {
            val factors = buildList {
                if (officialMatches.isEmpty()) {
                    add("Official government historical records have not been synced yet for $commodity.")
                } else {
                    add("Only ${dailySeries.size} historical trading day(s) available; at least $MIN_REQUIRED_POINTS distinct days are needed for validated trend forecasting.")
                }
                if (comparisons.size > 1) {
                    val spread = comparisons.first().latestModalPerQuintal - comparisons.last().latestModalPerQuintal
                    add("Cross-market price spread across ${comparisons.size} mandis is ₹${spread.roundToInt()}/quintal.")
                }
            }
            return ForecastComputationResult(
                commodityName = commodity,
                locationLabel = locLabel,
                targetDate = normalizeToIsoDate(targetDate),
                hasSufficientData = false,
                dataPointsUsed = dailySeries.size,
                officialPointsCount = officialMatches.size,
                sampleReferencePointsCount = commodityMatches.count { it.sampleData },
                latestRecord = latestRecord,
                previousModalPerQuintal = prevModal,
                recentChangePercent = recentChangePct,
                historicalSeries = dailySeries,
                forecastSeries = emptyList(),
                predictedMinPerQuintal = 0.0,
                predictedModalPerQuintal = 0.0,
                predictedMaxPerQuintal = 0.0,
                confidenceLevel = "Insufficient Data",
                validationMapePercent = null,
                modelVersion = MODEL_VERSION,
                trendDirection = "Insufficient Data",
                factors = factors,
                marketComparisons = comparisons
            )
        }

        // Fit EWMA + damped OLS regression on modal prices
        val values = dailySeries.map { it.modalPricePerQuintal }
        val days = dailySeries.map { (it.epochDay - dailySeries.first().epochDay).toDouble() }
        val slope = dampedOlsSlope(days, values)
        val ewmaLevel = computeEwma(values, alpha = 0.38)
        val residualStd = computeResidualStdDev(values, slope, days)

        // Walk-forward holdout validation on trailing points
        val mape = computeWalkForwardMape(dailySeries)

        val lastPoint = dailySeries.last()
        val targetEpoch = parseDateToEpochDay(targetDate) ?: (lastPoint.epochDay + 7L)
        val horizonDays = (targetEpoch - lastPoint.epochDay).toInt().coerceIn(1, 30)

        // Arrival pressure adjustment when arrival data exists
        val arrivals = dailySeries.mapNotNull { it.arrivalTonnes }
        val arrivalAdjFactor = if (arrivals.size >= 3 && arrivals.average() > 0.0) {
            val latestArrival = arrivals.last()
            val avgArrival = arrivals.average()
            val ratio = (latestArrival - avgArrival) / avgArrival
            // Higher arrivals mildly soften price; lower arrivals mildly support price (capped +-3%)
            (-ratio * 0.04).coerceIn(-0.03, 0.03)
        } else 0.0

        val forecastSteps = (1..horizonDays).map { step ->
            val damping = 1.0 / (1.0 + 0.06 * step)
            val baseProj = (ewmaLevel + slope * step * damping) * (1.0 + arrivalAdjFactor * min(1.0, step / 7.0))
            val modal = baseProj.coerceAtLeast(values.min() * 0.65)
            val bandHalfWidth = max(modal * 0.025, residualStd * sqrt(step.toDouble()) * 1.15)
            ForecastSeriesPoint(
                date = addDaysIso(lastPoint.date, step),
                predictedModalPerQuintal = modal,
                predictedMinPerQuintal = (modal - bandHalfWidth).coerceAtLeast(1.0),
                predictedMaxPerQuintal = modal + bandHalfWidth
            )
        }

        val finalTargetPoint = forecastSteps.last()
        val pctDeltaOverCurrent = if (lastPoint.modalPricePerQuintal > 0.0) {
            ((finalTargetPoint.predictedModalPerQuintal - lastPoint.modalPricePerQuintal) / lastPoint.modalPricePerQuintal) * 100.0
        } else 0.0

        val trendLabel = when {
            pctDeltaOverCurrent >= 1.5 -> "Rising"
            pctDeltaOverCurrent <= -1.5 -> "Softening"
            else -> "Stable"
        }

        val confidence = when {
            dailySeries.size >= 10 && (mape == null || mape <= 6.0) && officialMatches.isNotEmpty() -> "High"
            dailySeries.size >= 6 && (mape == null || mape <= 12.0) -> "Medium"
            else -> "Low"
        }

        val factors = buildList {
            add("Based on ${dailySeries.size} dated market observations using EWMA + damped linear trend ($MODEL_VERSION).")
            if (recentChangePct != null) {
                val sign = if (recentChangePct >= 0) "+" else ""
                add("Recent trading change: $sign${String.format(Locale.US, "%.1f", recentChangePct)}% vs previous market date.")
            }
            if (arrivals.size >= 3) {
                val latestArr = arrivals.last()
                val avgArr = arrivals.average()
                val arrivalNote = if (latestArr > avgArr * 1.1) "Above-average mandi arrivals (${latestArr.roundToInt()}T vs avg ${avgArr.roundToInt()}T) may temper upward rallies."
                else if (latestArr < avgArr * 0.9) "Lower mandi arrivals (${latestArr.roundToInt()}T vs avg ${avgArr.roundToInt()}T) support firmer prices."
                else "Steady mandi arrivals (~${avgArr.roundToInt()} tonnes/day) indicate balanced supply."
                add(arrivalNote)
            }
            if (comparisons.size > 1) {
                val top = comparisons.first()
                val low = comparisons.last()
                add("Regional spread: highest at ${top.mandi} (₹${top.latestModalPerQuintal.roundToInt()}/qtl) vs ${low.mandi} (₹${low.latestModalPerQuintal.roundToInt()}/qtl).")
            }
            if (mape != null) {
                add("Walk-forward validation error (MAPE): ${String.format(Locale.US, "%.1f", mape)}% across recent historical days.")
            }
        }

        return ForecastComputationResult(
            commodityName = commodity,
            locationLabel = locLabel,
            targetDate = finalTargetPoint.date,
            hasSufficientData = true,
            dataPointsUsed = dailySeries.size,
            officialPointsCount = officialMatches.size,
            sampleReferencePointsCount = commodityMatches.count { it.sampleData },
            latestRecord = latestRecord,
            previousModalPerQuintal = prevModal,
            recentChangePercent = recentChangePct,
            historicalSeries = dailySeries,
            forecastSeries = forecastSteps,
            predictedMinPerQuintal = finalTargetPoint.predictedMinPerQuintal,
            predictedModalPerQuintal = finalTargetPoint.predictedModalPerQuintal,
            predictedMaxPerQuintal = finalTargetPoint.predictedMaxPerQuintal,
            confidenceLevel = confidence,
            validationMapePercent = mape,
            modelVersion = MODEL_VERSION,
            trendDirection = trendLabel,
            factors = factors,
            marketComparisons = comparisons
        )
    }

    private fun computeEwma(values: List<Double>, alpha: Double): Double {
        var ewma = values.first()
        for (i in 1 until values.size) {
            ewma = alpha * values[i] + (1.0 - alpha) * ewma
        }
        return ewma
    }

    private fun dampedOlsSlope(x: List<Double>, y: List<Double>): Double {
        if (x.size < 2) return 0.0
        val meanX = x.average()
        val meanY = y.average()
        var num = 0.0
        var den = 0.0
        for (i in x.indices) {
            val dx = x[i] - meanX
            num += dx * (y[i] - meanY)
            den += dx * dx
        }
        if (den <= 1e-6) return 0.0
        val rawSlope = num / den
        val maxDailyShift = meanY * 0.015 // cap daily slope at 1.5% of mean price to prevent outlier explosion
        return rawSlope.coerceIn(-maxDailyShift, maxDailyShift)
    }

    private fun computeResidualStdDev(values: List<Double>, slope: Double, days: List<Double>): Double {
        if (values.size < 3) return values.lastOrNull()?.times(0.04) ?: 0.0
        val meanY = values.average()
        val meanX = days.average()
        val intercept = meanY - slope * meanX
        val sqErrors = values.indices.map { i ->
            val pred = intercept + slope * days[i]
            val err = values[i] - pred
            err * err
        }
        return sqrt(sqErrors.sum() / max(1, values.size - 2))
    }

    private fun computeWalkForwardMape(series: List<HistoricalPricePoint>): Double? {
        if (series.size < 5) return null
        val testCount = min(4, series.size - 3)
        val errors = mutableListOf<Double>()
        for (k in (series.size - testCount) until series.size) {
            val train = series.subList(0, k)
            val vals = train.map { it.modalPricePerQuintal }
            val xs = train.map { (it.epochDay - train.first().epochDay).toDouble() }
            val slope = dampedOlsSlope(xs, vals)
            val ewma = computeEwma(vals, 0.38)
            val step = (series[k].epochDay - train.last().epochDay).coerceAtLeast(1L).toDouble()
            val pred = ewma + slope * step * (1.0 / (1.0 + 0.06 * step))
            val actual = series[k].modalPricePerQuintal
            if (actual > 0.0) {
                errors += abs(actual - pred) / actual * 100.0
            }
        }
        return if (errors.isEmpty()) null else errors.average()
    }
}
