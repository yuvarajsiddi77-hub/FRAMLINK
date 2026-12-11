package com.example

import com.example.data.model.MarketPriceRecord
import com.example.market.GovernmentMarketApiClient
import com.example.market.PriceForecastingEngine
import com.example.market.PriceUnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgriMarketEngineTest {

    @Test
    fun unitConverter_handlesKgQuintalTonneAccurately() {
        assertEquals(2500.0, PriceUnitConverter.toPerQuintal(25.0, "kg"), 0.01)
        assertEquals(2500.0, PriceUnitConverter.toPerQuintal(2500.0, "quintal"), 0.01)
        assertEquals(2500.0, PriceUnitConverter.toPerQuintal(25000.0, "tonne"), 0.01)

        assertEquals(25.0, PriceUnitConverter.fromPerQuintal(2500.0, "kg"), 0.01)
        assertEquals(25000.0, PriceUnitConverter.fromPerQuintal(2500.0, "tonne"), 0.01)

        val lotValue = PriceUnitConverter.computeLotValueInr(2.0, "tonnes", 2400.0)
        assertEquals(48000.0, lotValue, 0.01)
    }

    @Test
    fun apiValidation_rejectsCorruptAndInvertedPricesAndDeduplicates() {
        val valid = GovernmentMarketApiClient.validateAndNormalizeRecord(
            commodity = "Onion",
            variety = "Red",
            state = "Maharashtra",
            district = "Nashik",
            mandi = "Lasalgaon",
            minPrice = 1800.0,
            maxPrice = 2400.0,
            modalPrice = 2150.0,
            arrivalTonnes = 320.0,
            rawDate = "10/12/2026"
        )
        assertNotNull(valid)
        assertEquals("2026-12-10", valid!!.recordedDate)
        assertEquals("official", valid.scope)
        assertFalse(valid.sampleData)

        // Same record should yield identical deterministic deduplication ID
        val duplicate = GovernmentMarketApiClient.validateAndNormalizeRecord(
            commodity = "onion",
            variety = "red",
            state = "maharashtra",
            district = "nashik",
            mandi = "lasalgaon",
            minPrice = 1800.0,
            maxPrice = 2400.0,
            modalPrice = 2150.0,
            arrivalTonnes = 320.0,
            rawDate = "2026-12-10"
        )
        assertNotNull(duplicate)
        assertEquals(valid.id, duplicate!!.id)

        // Different date -> distinct ID
        val differentDay = GovernmentMarketApiClient.validateAndNormalizeRecord(
            commodity = "Onion",
            variety = "Red",
            state = "Maharashtra",
            district = "Nashik",
            mandi = "Lasalgaon",
            minPrice = 1800.0,
            maxPrice = 2400.0,
            modalPrice = 2150.0,
            arrivalTonnes = 320.0,
            rawDate = "2026-12-11"
        )
        assertNotEquals(valid.id, differentDay!!.id)

        // Inverted min > max rejected
        val invalidRange = GovernmentMarketApiClient.validateAndNormalizeRecord(
            commodity = "Onion",
            variety = "Red",
            state = "Maharashtra",
            district = "Nashik",
            mandi = "Lasalgaon",
            minPrice = 2600.0,
            maxPrice = 2200.0,
            modalPrice = 2400.0,
            arrivalTonnes = 100.0,
            rawDate = "2026-12-10"
        )
        assertNull(invalidRange)

        // Zero / negative modal rejected
        val invalidZero = GovernmentMarketApiClient.validateAndNormalizeRecord(
            commodity = "Onion",
            variety = "Red",
            state = "Maharashtra",
            district = "Nashik",
            mandi = "Lasalgaon",
            minPrice = 0.0,
            maxPrice = 2200.0,
            modalPrice = 0.0,
            arrivalTonnes = null,
            rawDate = "2026-12-10"
        )
        assertNull(invalidZero)
    }

    @Test
    fun forecastingEngine_refusesToInventWithInsufficientPoints() {
        val sparseRecords = listOf(
            MarketPriceRecord(
                id = "r1", cropName = "Tomato", state = "Andhra Pradesh", district = "Chittoor",
                mandi = "Madanapalle", minPricePerQuintal = 1400.0, maxPricePerQuintal = 1900.0,
                modalPricePerQuintal = 1700.0, recordedDate = "2026-12-08", scope = "official", sampleData = false
            ),
            MarketPriceRecord(
                id = "r2", cropName = "Tomato", state = "Andhra Pradesh", district = "Chittoor",
                mandi = "Madanapalle", minPricePerQuintal = 1500.0, maxPricePerQuintal = 2000.0,
                modalPricePerQuintal = 1800.0, recordedDate = "2026-12-09", scope = "official", sampleData = false
            )
        )
        val result = PriceForecastingEngine.computeForecast(
            allRecords = sparseRecords,
            commodity = "Tomato",
            state = "Andhra Pradesh",
            district = "Chittoor",
            mandi = "Madanapalle",
            targetDate = "2026-12-16",
            includeSampleReferenceInFallback = false
        )
        assertFalse(result.hasSufficientData)
        assertEquals("Insufficient Data", result.confidenceLevel)
        assertEquals("Insufficient Data", result.trendDirection)
        assertEquals(0.0, result.predictedModalPerQuintal, 0.001)
    }

    @Test
    fun forecastingEngine_computesValidatedRangeWithSufficientHistory() {
        val officialSeries = (1..8).map { day ->
            val modal = 2000.0 + day * 35.0
            MarketPriceRecord(
                id = "p_$day",
                cropName = "Sona Masoori Paddy",
                variety = "BPT-5204",
                state = "Andhra Pradesh",
                district = "Guntur",
                mandi = "Guntur Mandi",
                minPricePerQuintal = modal - 120.0,
                maxPricePerQuintal = modal + 140.0,
                modalPricePerQuintal = modal,
                arrivalTonnes = 450.0,
                recordedDate = "2026-12-0$day",
                source = GovernmentMarketApiClient.SOURCE_OGD_AGMARKNET,
                scope = "official",
                sampleData = false
            )
        } + MarketPriceRecord(
            id = "p_other",
            cropName = "Sona Masoori Paddy",
            variety = "BPT-5204",
            state = "Andhra Pradesh",
            district = "Krishna",
            mandi = "Vijayawada",
            minPricePerQuintal = 2100.0,
            maxPricePerQuintal = 2450.0,
            modalPricePerQuintal = 2320.0,
            arrivalTonnes = 310.0,
            recordedDate = "2026-12-08",
            source = GovernmentMarketApiClient.SOURCE_OGD_AGMARKNET,
            scope = "official",
            sampleData = false
        )

        val forecast = PriceForecastingEngine.computeForecast(
            allRecords = officialSeries,
            commodity = "Paddy",
            state = "Andhra Pradesh",
            district = "Guntur",
            mandi = "Guntur Mandi",
            targetDate = "2026-12-15",
            includeSampleReferenceInFallback = false
        )

        assertTrue(forecast.hasSufficientData)
        assertEquals(8, forecast.dataPointsUsed)
        assertTrue(forecast.predictedMinPerQuintal > 0.0)
        assertTrue(forecast.predictedMinPerQuintal <= forecast.predictedModalPerQuintal)
        assertTrue(forecast.predictedModalPerQuintal <= forecast.predictedMaxPerQuintal)
        assertEquals("Rising", forecast.trendDirection)
        assertNotNull(forecast.validationMapePercent)
        assertTrue(forecast.marketComparisons.size >= 2)
    }
}
