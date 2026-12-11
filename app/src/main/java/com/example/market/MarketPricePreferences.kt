package com.example.market

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MarketPriceRecord
import com.example.data.model.PriceSyncLog
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.marketDataStore: DataStore<Preferences> by preferencesDataStore(name = "agribridge_market_prefs")

data class MarketSyncSettings(
    val syncFrequencyHours: Int = 24,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncStatus: String = "NOT_RUN",
    val lastSyncSource: String = "data.gov.in / AGMARKNET",
    val lastRecordsRetrieved: Int = 0,
    val lastDuplicatesSkipped: Int = 0,
    val lastErrorMessage: String = "",
    val preferredLanguage: String = "en",
    val savedState: String = "Andhra Pradesh",
    val savedDistrict: String = "Guntur",
    val savedTown: String = "",
)

class MarketPricePreferences(private val context: Context) {
    private object Keys {
        val SYNC_FREQ_HOURS = intPreferencesKey("sync_frequency_hours")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_epoch_ms")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val LAST_SYNC_SOURCE = stringPreferencesKey("last_sync_source")
        val LAST_RECORDS_COUNT = intPreferencesKey("last_records_retrieved")
        val LAST_DUPES_COUNT = intPreferencesKey("last_duplicates_skipped")
        val LAST_ERROR_MSG = stringPreferencesKey("last_sync_error_message")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val SAVED_STATE = stringPreferencesKey("saved_state")
        val SAVED_DISTRICT = stringPreferencesKey("saved_district")
        val SAVED_TOWN = stringPreferencesKey("saved_town")
        val CACHED_OFFICIAL_PRICES = stringPreferencesKey("cached_official_prices_json")
        val LOCAL_SYNC_LOGS = stringPreferencesKey("local_sync_logs_json")
    }

    val syncSettingsFlow: Flow<MarketSyncSettings> = context.marketDataStore.data.map { prefs ->
        MarketSyncSettings(
            syncFrequencyHours = prefs[Keys.SYNC_FREQ_HOURS] ?: 24,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "NOT_RUN",
            lastSyncSource = prefs[Keys.LAST_SYNC_SOURCE] ?: "data.gov.in / AGMARKNET",
            lastRecordsRetrieved = prefs[Keys.LAST_RECORDS_COUNT] ?: 0,
            lastDuplicatesSkipped = prefs[Keys.LAST_DUPES_COUNT] ?: 0,
            lastErrorMessage = prefs[Keys.LAST_ERROR_MSG] ?: "",
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "en",
            savedState = prefs[Keys.SAVED_STATE] ?: "Andhra Pradesh",
            savedDistrict = prefs[Keys.SAVED_DISTRICT] ?: "Guntur",
            savedTown = prefs[Keys.SAVED_TOWN] ?: ""
        )
    }

    val cachedOfficialPricesFlow: Flow<List<MarketPriceRecord>> = context.marketDataStore.data.map { prefs ->
        parseMarketPricesJson(prefs[Keys.CACHED_OFFICIAL_PRICES].orEmpty())
    }

    val localSyncLogsFlow: Flow<List<PriceSyncLog>> = context.marketDataStore.data.map { prefs ->
        parseSyncLogsJson(prefs[Keys.LOCAL_SYNC_LOGS].orEmpty())
    }

    suspend fun getSettingsOnce(): MarketSyncSettings = syncSettingsFlow.first()

    suspend fun getCachedOfficialPricesOnce(): List<MarketPriceRecord> = cachedOfficialPricesFlow.first()

    suspend fun saveUserLocaleAndLocation(
        languageCode: String,
        state: String,
        district: String,
        town: String,
    ) {
        context.marketDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = languageCode.ifBlank { "en" }
            if (state.isNotBlank()) prefs[Keys.SAVED_STATE] = state
            if (district.isNotBlank()) prefs[Keys.SAVED_DISTRICT] = district
            prefs[Keys.SAVED_TOWN] = town
        }
    }

    suspend fun setSyncFrequencyHours(hours: Int) {
        val safeHours = hours.coerceIn(6, 72)
        context.marketDataStore.edit { prefs ->
            prefs[Keys.SYNC_FREQ_HOURS] = safeHours
        }
    }

    suspend fun mergeOfficialPricesAndLogSync(
        newRecords: List<MarketPriceRecord>,
        sourceName: String,
        syncStatus: String,
        duplicatesSkipped: Int,
        errorMessage: String,
        syncTimeMs: Long = System.currentTimeMillis(),
    ): List<MarketPriceRecord> {
        var mergedList: List<MarketPriceRecord> = emptyList()
        context.marketDataStore.edit { prefs ->
            val existing = parseMarketPricesJson(prefs[Keys.CACHED_OFFICIAL_PRICES].orEmpty())
            val byId = LinkedHashMap<String, MarketPriceRecord>()
            existing.forEach { byId[it.id] = it }
            newRecords.forEach { byId[it.id] = it }

            // Retain up to 400 newest official records locally so historical trend series are rich and fast
            mergedList = byId.values
                .sortedByDescending { PriceForecastingEngine.parseDateToEpochDay(it.recordedDate) ?: 0L }
                .take(400)

            prefs[Keys.CACHED_OFFICIAL_PRICES] = serializeMarketPricesJson(mergedList)
            if (syncStatus == "SUCCESS" || syncStatus == "PARTIAL") {
                prefs[Keys.LAST_SYNC_MS] = syncTimeMs
            }
            prefs[Keys.LAST_SYNC_STATUS] = syncStatus
            prefs[Keys.LAST_SYNC_SOURCE] = sourceName
            prefs[Keys.LAST_RECORDS_COUNT] = newRecords.size
            prefs[Keys.LAST_DUPES_COUNT] = duplicatesSkipped
            prefs[Keys.LAST_ERROR_MSG] = errorMessage.take(500)

            val existingLogs = parseSyncLogsJson(prefs[Keys.LOCAL_SYNC_LOGS].orEmpty()).toMutableList()
            val newLog = PriceSyncLog(
                id = "log_$syncTimeMs",
                sourceName = sourceName,
                syncStatus = syncStatus,
                recordsRetrieved = newRecords.size,
                duplicatesSkipped = duplicatesSkipped,
                lastSyncTime = Timestamp(syncTimeMs / 1000L, ((syncTimeMs % 1000L) * 1_000_000L).toInt()),
                errorMessage = errorMessage.take(500),
                scope = "sync_log"
            )
            existingLogs.add(0, newLog)
            prefs[Keys.LOCAL_SYNC_LOGS] = serializeSyncLogsJson(existingLogs.take(20))
        }
        return mergedList
    }

    private fun serializeMarketPricesJson(records: List<MarketPriceRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("cropName", r.cropName)
                put("variety", r.variety)
                put("state", r.state)
                put("mandi", r.mandi)
                put("district", r.district)
                put("min", r.minPricePerQuintal)
                put("max", r.maxPricePerQuintal)
                put("modal", r.modalPricePerQuintal)
                put("unit", r.priceUnit)
                if (r.arrivalTonnes != null) put("arrival", r.arrivalTonnes)
                put("source", r.source)
                put("date", r.recordedDate)
                put("scope", r.scope)
                put("sampleData", r.sampleData)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseMarketPricesJson(raw: String): List<MarketPriceRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MarketPriceRecord(
                            id = o.optString("id"),
                            cropName = o.optString("cropName"),
                            variety = o.optString("variety", "Standard"),
                            state = o.optString("state"),
                            mandi = o.optString("mandi"),
                            district = o.optString("district"),
                            minPricePerQuintal = o.optDouble("min", 0.0),
                            maxPricePerQuintal = o.optDouble("max", 0.0),
                            modalPricePerQuintal = o.optDouble("modal", 0.0),
                            priceUnit = o.optString("unit", "quintal"),
                            arrivalTonnes = if (o.has("arrival") && !o.isNull("arrival")) o.optDouble("arrival") else null,
                            source = o.optString("source"),
                            recordedDate = o.optString("date"),
                            scope = o.optString("scope", "official"),
                            sampleData = o.optBoolean("sampleData", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeSyncLogsJson(logs: List<PriceSyncLog>): String {
        val arr = JSONArray()
        logs.forEach { l ->
            val obj = JSONObject().apply {
                put("id", l.id)
                put("sourceName", l.sourceName)
                put("syncStatus", l.syncStatus)
                put("recordsRetrieved", l.recordsRetrieved)
                put("duplicatesSkipped", l.duplicatesSkipped)
                put("syncSec", l.lastSyncTime?.seconds ?: 0L)
                put("errorMessage", l.errorMessage)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseSyncLogsJson(raw: String): List<PriceSyncLog> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val sec = o.optLong("syncSec", 0L)
                    add(
                        PriceSyncLog(
                            id = o.optString("id"),
                            sourceName = o.optString("sourceName"),
                            syncStatus = o.optString("syncStatus"),
                            recordsRetrieved = o.optInt("recordsRetrieved", 0),
                            duplicatesSkipped = o.optInt("duplicatesSkipped", 0),
                            lastSyncTime = if (sec > 0L) Timestamp(sec, 0) else null,
                            errorMessage = o.optString("errorMessage"),
                            scope = "sync_log"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
