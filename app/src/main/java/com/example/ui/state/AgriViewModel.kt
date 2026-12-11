package com.example.ui.state

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AgriAiService
import com.example.ai.ParsedCropDraft
import com.example.ai.PhotoAssistResult
import com.example.data.model.AgriConstants
import com.example.data.model.BuyerRequirement
import com.example.data.model.CropListing
import com.example.data.model.CropStatus
import com.example.data.model.Enquiry
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.ListingReport
import com.example.data.model.MarketPriceRecord
import com.example.data.model.NotificationItem
import com.example.data.model.PriceAlertRecord
import com.example.data.model.PricePredictionRecord
import com.example.data.model.PriceSyncLog
import com.example.data.model.PublicProfile
import com.example.data.model.SampleMarketplaceData
import com.example.data.model.SavedListing
import com.example.data.model.SmartMatchResult
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.repository.AgriRepository
import com.example.market.ForecastComputationResult
import com.example.market.GovernmentMarketApiClient
import com.example.market.GovtSourceHealth
import com.example.market.MarketPricePreferences
import com.example.market.MarketPriceSyncWorker
import com.example.market.MarketSyncSettings
import com.example.market.PriceForecastingEngine
import com.example.market.PriceUnitConverter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class MarketplaceFilterState(
    val query: String = "",
    val category: String = "All",
    val district: String = "All Districts",
    val qualityGrade: String = "All Grades",
    val maxPrice: String = "",
    val minQuantity: String = "",
    val onlyAvailable: Boolean = false,
)

class AgriViewModel(
    private val appContext: Context,
    private val repository: AgriRepository,
    private val aiService: AgriAiService,
    private val marketPrefs: MarketPricePreferences,
    private val govtApiClient: GovernmentMarketApiClient = GovernmentMarketApiClient(),
    val currentUserId: String,
    val currentUserEmail: String?,
    val currentUserName: String?,
    isEmailVerified: Boolean,
) : ViewModel() {

    private companion object {
        const val TAG = "AgriViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val isAdmin: Boolean =
        currentUserEmail.equals(AgriConstants.ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading, label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toUiStateFlow(label = "profile")

    val publicProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles(currentUserId).toUiStateFlow(label = "directory")

    val marketplaceListingsState: StateFlow<UiState<List<CropListing>>> =
        repository.observeMarketplaceListings(currentUserId)
            .map { live ->
                val liveIds = live.map { it.id }.toSet()
                val missingSamples = SampleMarketplaceData.sampleListings.filter { it.id !in liveIds }
                live + missingSamples
            }
            .toUiStateFlow(label = "listings")

    val myListingsState: StateFlow<UiState<List<CropListing>>> =
        repository.observeMyListings(currentUserId).toUiStateFlow(label = "my listings")

    val buyerRequirementsState: StateFlow<UiState<List<BuyerRequirement>>> =
        repository.observeMarketplaceRequirements(currentUserId)
            .map { live ->
                val liveIds = live.map { it.id }.toSet()
                val missingSamples = SampleMarketplaceData.sampleBuyerRequirements.filter { it.id !in liveIds }
                live + missingSamples
            }
            .toUiStateFlow(label = "requirements")

    val buyerEnquiriesState: StateFlow<UiState<List<Enquiry>>> =
        repository.observeBuyerEnquiries(currentUserId).toUiStateFlow(label = "buyer enquiries")

    val farmerEnquiriesState: StateFlow<UiState<List<Enquiry>>> =
        repository.observeFarmerEnquiries(currentUserId).toUiStateFlow(label = "seller enquiries")

    val savedListingsState: StateFlow<UiState<List<SavedListing>>> =
        repository.observeSavedListings(currentUserId).toUiStateFlow(label = "saved listings")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow(label = "notifications")

    /**
     * Merges Firestore official/reference prices, locally synced DataStore official prices,
     * and clearly labeled offline sample reference benchmarks.
     */
    val marketPricesState: StateFlow<UiState<List<MarketPriceRecord>>> = combine(
        repository.observeMarketPrices(currentUserId).catch { emit(emptyList()) },
        marketPrefs.cachedOfficialPricesFlow
    ) { firestoreRecords, cachedOfficial ->
        val merged = LinkedHashMap<String, MarketPriceRecord>()
        SampleMarketplaceData.referenceMarketPrices.forEach { merged[it.id] = it }
        cachedOfficial.forEach { merged[it.id] = it }
        firestoreRecords.forEach { merged[it.id] = it }
        merged.values.sortedWith(
            compareBy<MarketPriceRecord> { it.sampleData }
                .thenByDescending { PriceForecastingEngine.parseDateToEpochDay(it.recordedDate) ?: 0L }
        )
    }.toUiStateFlow(label = "market prices")

    val pricePredictionsState: StateFlow<UiState<List<PricePredictionRecord>>> =
        repository.observePricePredictions(currentUserId).toUiStateFlow(label = "price predictions")

    val priceAlertsState: StateFlow<UiState<List<PriceAlertRecord>>> =
        repository.observePriceAlerts(currentUserId).toUiStateFlow(label = "price alerts")

    val syncLogsState: StateFlow<List<PriceSyncLog>> = combine(
        repository.observePriceSyncLogs(currentUserId).catch { emit(emptyList()) },
        marketPrefs.localSyncLogsFlow
    ) { cloudLogs, localLogs ->
        (cloudLogs + localLogs)
            .distinctBy { "${it.sourceName}_${it.syncStatus}_${it.lastSyncTime?.seconds ?: 0L}" }
            .sortedByDescending { it.lastSyncTime?.seconds ?: 0L }
            .take(25)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val syncSettingsState: StateFlow<MarketSyncSettings> = marketPrefs.syncSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MarketSyncSettings())

    val adminUsersState: StateFlow<UiState<List<UserAccount>>> =
        if (isAdmin) repository.observeAllUsersForAdmin(currentUserId).toUiStateFlow(label = "admin users")
        else flowOf(emptyList<UserAccount>()).toUiStateFlow(UiState.Success(emptyList()), "admin users")

    val adminReportsState: StateFlow<UiState<List<ListingReport>>> =
        if (isAdmin) repository.observeAllReportsForAdmin(currentUserId).toUiStateFlow(label = "admin reports")
        else flowOf(emptyList<ListingReport>()).toUiStateFlow(UiState.Success(emptyList()), "admin reports")

    val adminAllListingsState: StateFlow<UiState<List<CropListing>>> =
        if (isAdmin) repository.observeAllListingsForAdmin(currentUserId).toUiStateFlow(label = "admin listings")
        else flowOf(emptyList<CropListing>()).toUiStateFlow(UiState.Success(emptyList()), "admin listings")

    private val _filterState = MutableStateFlow(MarketplaceFilterState())
    val filterState: StateFlow<MarketplaceFilterState> = _filterState.asStateFlow()

    val filteredListings: StateFlow<List<CropListing>> = combine(
        marketplaceListingsState,
        _filterState
    ) { state, filter ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        val maxP = filter.maxPrice.toDoubleOrNull()
        val minQ = filter.minQuantity.toDoubleOrNull()
        items.filter { item ->
            val matchesQuery = matchesSearchQuery(item, filter.query)
            val matchesCategory = AgriConstants.matchesCategory(item.category, filter.category, item.cropName)
            val matchesDistrict = filter.district == "All Districts" ||
                item.district.equals(filter.district, ignoreCase = true)
            val matchesGrade = filter.qualityGrade == "All Grades" ||
                item.qualityGrade.equals(filter.qualityGrade, ignoreCase = true)
            val matchesPrice = maxP == null || item.pricePerUnit <= maxP
            val matchesQty = minQ == null || item.quantity >= minQ
            val matchesStatus = !filter.onlyAvailable || item.status == CropStatus.AVAILABLE.label
            matchesQuery && matchesCategory && matchesDistrict && matchesGrade && matchesPrice && matchesQty && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isSyncingMarket = MutableStateFlow(false)
    val isSyncingMarket: StateFlow<Boolean> = _isSyncingMarket.asStateFlow()

    private val _sourceHealthState = MutableStateFlow<List<GovtSourceHealth>>(emptyList())
    val sourceHealthState: StateFlow<List<GovtSourceHealth>> = _sourceHealthState.asStateFlow()

    private val _forecastResultState = MutableStateFlow<ForecastComputationResult?>(null)
    val forecastResultState: StateFlow<ForecastComputationResult?> = _forecastResultState.asStateFlow()

    private val _forecastExplanationState = MutableStateFlow<UiState<String>?>(null)
    val forecastExplanationState: StateFlow<UiState<String>?> = _forecastExplanationState.asStateFlow()

    private val _voiceParseState = MutableStateFlow<UiState<ParsedCropDraft>?>(null)
    val voiceParseState: StateFlow<UiState<ParsedCropDraft>?> = _voiceParseState.asStateFlow()

    private val _photoAssistState = MutableStateFlow<UiState<PhotoAssistResult>?>(null)
    val photoAssistState: StateFlow<UiState<PhotoAssistResult>?> = _photoAssistState.asStateFlow()

    private val _smartMatchInsightState = MutableStateFlow<UiState<String>?>(null)
    val smartMatchInsightState: StateFlow<UiState<String>?> = _smartMatchInsightState.asStateFlow()

    private val _priceInsightState = MutableStateFlow<UiState<String>?>(null)
    val priceInsightState: StateFlow<UiState<String>?> = _priceInsightState.asStateFlow()

    init {
        viewModelScope.launch {
            userAccountState.collect { st ->
                val account = (st as? UiState.Success)?.data
                if (account != null) {
                    marketPrefs.saveUserLocaleAndLocation(
                        languageCode = account.preferredLanguage.ifBlank { "en" },
                        state = account.state.ifBlank { "Andhra Pradesh" },
                        district = account.district.ifBlank { "Guntur" },
                        town = account.town
                    )
                }
            }
        }
    }

    private fun matchesSearchQuery(item: CropListing, rawQuery: String): Boolean {
        val q = rawQuery.trim()
        if (q.isBlank()) return true
        val normQ = q.lowercase(Locale.US)
        if (item.cropName.lowercase(Locale.US).contains(normQ) ||
            item.variety.lowercase(Locale.US).contains(normQ) ||
            item.category.lowercase(Locale.US).contains(normQ) ||
            item.district.lowercase(Locale.US).contains(normQ) ||
            item.town.lowercase(Locale.US).contains(normQ)
        ) {
            return true
        }
        // Multilingual alias matching (e.g., Telugu/Hindi/Tamil spoken or typed words matching crop names)
        val combinedItem = "${item.cropName} ${item.variety} ${item.category}".lowercase(Locale.US)
        for ((canonical, aliases) in AgriConstants.CROP_SEARCH_ALIASES) {
            val queryHitsAlias = normQ.contains(canonical) || aliases.any { alias ->
                val lowAlias = alias.lowercase(Locale.US)
                normQ.contains(lowAlias) || lowAlias.contains(normQ)
            }
            if (queryHitsAlias && combinedItem.contains(canonical)) {
                return true
            }
        }
        return false
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearVoiceParseState() {
        _voiceParseState.value = null
    }

    fun clearPhotoAssistState() {
        _photoAssistState.value = null
    }

    fun clearSmartMatchInsight() {
        _smartMatchInsightState.value = null
    }

    fun clearPriceInsight() {
        _priceInsightState.value = null
    }

    fun updateFilter(transform: (MarketplaceFilterState) -> MarketplaceFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun resetFilters() {
        _filterState.value = MarketplaceFilterState()
    }

    fun saveProfile(
        displayName: String,
        role: String,
        phone: String,
        state: String,
        district: String,
        town: String,
        preferredLanguage: String,
        farmOrCompanyName: String,
        requestVerification: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val current = (userAccountState.value as? UiState.Success)?.data
            val res = repository.saveUserProfile(
                displayName = displayName,
                role = role,
                phone = phone,
                state = state,
                district = district,
                town = town,
                preferredLanguage = preferredLanguage,
                farmOrCompanyName = farmOrCompanyName,
                requestVerification = requestVerification,
                existingAccount = current
            )
            res.onSuccess {
                marketPrefs.saveUserLocaleAndLocation(preferredLanguage, state, district, town)
                _actionMessage.value = "Profile saved successfully."
                onComplete()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save profile."
            }
            _isBusy.value = false
        }
    }

    fun switchRoleQuick(newRole: String) {
        val current = (userAccountState.value as? UiState.Success)?.data ?: return
        saveProfile(
            displayName = current.displayName,
            role = newRole,
            phone = current.phone,
            state = current.state.ifBlank { "Andhra Pradesh" },
            district = current.district,
            town = current.town,
            preferredLanguage = current.preferredLanguage.ifBlank { "en" },
            farmOrCompanyName = current.farmOrCompanyName,
            requestVerification = current.verificationRequested
        )
    }

    fun publishCropListing(
        existingListingId: String?,
        cropName: String,
        variety: String,
        category: String,
        quantity: Double,
        quantityUnit: String,
        pricePerUnit: Double,
        priceUnit: String,
        qualityGrade: String,
        harvestDate: String,
        availableFrom: String,
        district: String,
        town: String,
        description: String,
        transportAvailable: Boolean,
        status: String,
        imageTokens: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val account = (userAccountState.value as? UiState.Success)?.data
            val sellerName = account?.displayName?.ifBlank { currentUserName ?: "Seller" }
                ?: (currentUserName ?: "Seller")
            val requirements = (buyerRequirementsState.value as? UiState.Success)?.data ?: emptyList()

            val res = repository.publishOrUpdateCropListing(
                existingListingId = existingListingId,
                farmerName = sellerName,
                farmerVerified = account?.verified ?: false,
                cropName = cropName,
                variety = variety,
                category = category,
                quantity = quantity,
                quantityUnit = quantityUnit,
                pricePerUnit = pricePerUnit,
                priceUnit = priceUnit,
                qualityGrade = qualityGrade,
                harvestDate = harvestDate,
                availableFrom = availableFrom,
                district = district,
                town = town,
                description = description,
                transportAvailable = transportAvailable,
                status = status,
                imageTokens = imageTokens,
                openRequirements = requirements
            )
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (existingListingId == null) {
                    "Crop listing published to marketplace."
                } else {
                    "Crop listing updated."
                }
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to save crop listing."
            }
        }
    }

    fun updateListingStatus(listingId: String, newStatus: String) {
        viewModelScope.launch {
            val res = repository.updateListingStatus(listingId, newStatus)
            res.onSuccess {
                _actionMessage.value = "Listing marked as $newStatus."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update status."
            }
        }
    }

    fun deleteCropListing(listingId: String) {
        viewModelScope.launch {
            val res = repository.deleteCropListing(listingId)
            res.onSuccess {
                _actionMessage.value = "Listing deleted."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to delete listing."
            }
        }
    }

    fun postBuyerRequirement(
        cropName: String,
        category: String,
        requiredQuantity: Double,
        quantityUnit: String,
        maxPricePerUnit: Double,
        priceUnit: String,
        preferredGrade: String,
        district: String,
        town: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val account = (userAccountState.value as? UiState.Success)?.data
            val buyerName = account?.displayName?.ifBlank { currentUserName ?: "Buyer" }
                ?: (currentUserName ?: "Buyer")
            val res = repository.postBuyerRequirement(
                buyerName = buyerName,
                cropName = cropName,
                category = category,
                requiredQuantity = requiredQuantity,
                quantityUnit = quantityUnit,
                maxPricePerUnit = maxPricePerUnit,
                priceUnit = priceUnit,
                preferredGrade = preferredGrade,
                district = district,
                town = town,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Buyer requirement posted. Smart matches updated!"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to post requirement."
            }
        }
    }

    fun sendEnquiry(
        listing: CropListing,
        requestedQuantity: Double,
        offeredPrice: Double,
        message: String,
        buyerContactNote: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val account = (userAccountState.value as? UiState.Success)?.data
            val buyerName = account?.displayName?.ifBlank { currentUserName ?: "Buyer" }
                ?: (currentUserName ?: "Buyer")
            val res = repository.sendEnquiry(
                listing = listing,
                buyerName = buyerName,
                requestedQuantity = requestedQuantity,
                offeredPrice = offeredPrice,
                message = message,
                buyerContactNote = buyerContactNote
            )
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Enquiry sent! Seller can now review and share contact details."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to send enquiry."
            }
        }
    }

    fun respondToEnquiry(enquiry: Enquiry, accept: Boolean, replyMessage: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val account = (userAccountState.value as? UiState.Success)?.data
            val phoneToShare = if (accept) {
                account?.phone?.ifBlank { "Shared via FarmLink profile (${account.email})" }
                    ?: "Contact approved via FarmLink"
            } else {
                ""
            }
            val res = repository.respondToEnquiry(enquiry, accept, phoneToShare, replyMessage)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (accept) {
                    "Enquiry accepted and contact details shared."
                } else {
                    "Enquiry declined."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to respond to enquiry."
            }
        }
    }

    fun toggleSavedListing(listing: CropListing, currentlySaved: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleSaveListing(listing, currentlySaved)
            res.onSuccess {
                _actionMessage.value = if (currentlySaved) "Removed from saved crops." else "Saved to your crop shortlist."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to update saved list."
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun reportListing(listing: CropListing, reason: String, details: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val account = (userAccountState.value as? UiState.Success)?.data
            val reporterName = account?.displayName?.ifBlank { currentUserName ?: "User" }
                ?: (currentUserName ?: "User")
            val res = repository.reportListing(listing, reporterName, reason, details)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Report submitted for admin review."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to submit report."
            }
        }
    }

    // --- Official Government Sync, Forecasting & Price Alerts ---

    fun syncGovernmentMarketPrices(
        preferredState: String? = null,
        preferredCommodity: String? = null,
    ) {
        if (_isSyncingMarket.value) return
        viewModelScope.launch {
            _isSyncingMarket.value = true
            val previousPrices = (marketPricesState.value as? UiState.Success)?.data ?: emptyList()
            val account = (userAccountState.value as? UiState.Success)?.data
            val stateToQuery = preferredState ?: account?.state

            val result = govtApiClient.syncLatestOfficialPrices(
                preferredState = stateToQuery,
                preferredCommodity = preferredCommodity,
                enforceRateLimit = true
            )
            _sourceHealthState.value = result.sourceHealthList

            marketPrefs.mergeOfficialPricesAndLogSync(
                newRecords = result.records,
                sourceName = result.sourceName,
                syncStatus = result.syncStatus,
                duplicatesSkipped = result.duplicatesSkipped,
                errorMessage = result.errorMessage
            )

            // If user is Admin, also persist shared official records & sync log to Firestore
            if (isAdmin) {
                repository.adminPersistOfficialPricesAndSyncLog(
                    records = result.records,
                    sourceName = result.sourceName,
                    syncStatus = result.syncStatus,
                    duplicatesSkipped = result.duplicatesSkipped,
                    errorMessage = result.errorMessage
                )
            }

            // Evaluate active Price Alerts against newly synced records
            val alerts = (priceAlertsState.value as? UiState.Success)?.data ?: emptyList()
            val triggered = MarketPriceSyncWorker.evaluateAndNotifyAlerts(
                context = appContext,
                alerts = alerts,
                previousRecords = previousPrices,
                freshRecords = result.records
            )
            triggered.forEach { (alert, msg) ->
                val latestDate = result.records.maxOfOrNull { it.recordedDate } ?: PriceForecastingEngine.todayIso()
                repository.savePriceAlertNotification(
                    alertId = alert.id,
                    recordedDate = latestDate,
                    title = "Price Alert: ${alert.commodityName}",
                    body = msg
                )
            }

            _actionMessage.value = when (result.syncStatus) {
                "SUCCESS" -> "Synced ${result.records.size} official mandi price records (${result.duplicatesSkipped} duplicates skipped)."
                "KEY_MISSING" -> "Official API key missing (DATA_GOV_IN_API_KEY). Showing last saved/reference data only."
                "PARTIAL" -> result.errorMessage.ifBlank { "Partial sync completed (${result.records.size} records)." }
                else -> result.errorMessage.ifBlank { "Official government source unavailable; showing last cached data." }
            }
            _isSyncingMarket.value = false
        }
    }

    fun updateSyncFrequencyHours(hours: Int) {
        viewModelScope.launch {
            marketPrefs.setSyncFrequencyHours(hours)
            MarketPriceSyncWorker.schedulePeriodicSync(appContext, hours)
            _actionMessage.value = "Automatic government market sync scheduled every ${hours}h."
        }
    }

    fun analyzePriceIntelligence(
        commodity: String,
        state: String?,
        district: String?,
        mandi: String?,
        targetDate: String,
        displayUnit: String,
        requestAiSummary: Boolean = true,
        includeSampleReferenceInFallback: Boolean = false,
    ) {
        val records = (marketPricesState.value as? UiState.Success)?.data ?: emptyList()
        val forecast = PriceForecastingEngine.computeForecast(
            allRecords = records,
            commodity = commodity,
            state = state,
            district = district,
            mandi = mandi,
            targetDate = targetDate,
            includeSampleReferenceInFallback = includeSampleReferenceInFallback
        )
        _forecastResultState.value = forecast

        viewModelScope.launch {
            if (forecast.hasSufficientData) {
                repository.savePricePrediction(
                    PricePredictionRecord(
                        commodityName = forecast.commodityName,
                        location = forecast.locationLabel,
                        state = state.orEmpty(),
                        district = district.orEmpty(),
                        targetDate = forecast.targetDate,
                        predictedMinimum = forecast.predictedMinPerQuintal,
                        predictedMaximum = forecast.predictedMaxPerQuintal,
                        predictedModal = forecast.predictedModalPerQuintal,
                        priceUnit = "quintal",
                        confidenceLevel = forecast.confidenceLevel,
                        modelVersion = forecast.modelVersion,
                        factorsSummary = forecast.factors.joinToString(" • "),
                        dataPointsUsed = forecast.dataPointsUsed
                    )
                )
            }
            if (requestAiSummary) {
                _forecastExplanationState.value = UiState.Loading
                val account = (userAccountState.value as? UiState.Success)?.data
                val langName = IndiaGeoAndLanguages.findLanguage(account?.preferredLanguage).englishName
                val res = aiService.explainPriceForecast(forecast, displayUnit, langName)
                res.onSuccess { text ->
                    _forecastExplanationState.value = UiState.Success(text)
                }.onFailure { err ->
                    _forecastExplanationState.value = UiState.Error(
                        err.localizedMessage ?: "AI explanation unavailable."
                    )
                }
            }
        }
    }

    fun createPriceAlert(
        commodityName: String,
        state: String,
        district: String,
        targetPrice: Double,
        priceUnit: String,
        condition: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.savePriceAlert(
                commodityName = commodityName,
                state = state,
                district = district,
                targetPrice = targetPrice,
                priceUnit = priceUnit,
                alertCondition = condition
            ).onSuccess {
                _actionMessage.value = "Price alert saved for $commodityName."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to save price alert."
            }
            _isBusy.value = false
        }
    }

    fun togglePriceAlert(alertId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.togglePriceAlert(alertId, enabled)
        }
    }

    fun deletePriceAlert(alertId: String) {
        viewModelScope.launch {
            repository.deletePriceAlert(alertId)
                .onSuccess { _actionMessage.value = "Price alert removed." }
        }
    }

    fun lookupListingMarketSuggestion(
        cropName: String,
        district: String,
        priceUnit: String,
    ): MarketPriceRecord? {
        if (cropName.trim().length < 2) return null
        val records = (marketPricesState.value as? UiState.Success)?.data ?: return null
        val cropMatched = records.filter { PriceForecastingEngine.matchesCommodity(it.cropName, cropName) }
        if (cropMatched.isEmpty()) return null
        val officialDistrict = cropMatched.firstOrNull { !it.sampleData && it.district.equals(district, ignoreCase = true) }
        val anyOfficial = cropMatched.firstOrNull { !it.sampleData }
        val districtRef = cropMatched.firstOrNull { it.district.equals(district, ignoreCase = true) }
        return officialDistrict ?: anyOfficial ?: districtRef ?: cropMatched.first()
    }

    // --- Smart Features & AI ---

    fun parseTeluguVoiceInput(spokenText: String) {
        if (spokenText.isBlank()) {
            _voiceParseState.value = UiState.Error("Please speak or type a crop description first.")
            return
        }
        viewModelScope.launch {
            _voiceParseState.value = UiState.Loading
            val res = aiService.parseTeluguOrEnglishVoiceToListing(spokenText)
            res.onSuccess { draft ->
                _voiceParseState.value = UiState.Success(draft)
            }.onFailure { err ->
                _voiceParseState.value = UiState.Error(
                    err.localizedMessage ?: "AI could not parse voice description."
                )
            }
        }
    }

    fun analyzeCropPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _photoAssistState.value = UiState.Loading
            val res = aiService.analyzeCropPhoto(bitmap)
            res.onSuccess { result ->
                _photoAssistState.value = UiState.Success(result)
            }.onFailure { err ->
                _photoAssistState.value = UiState.Error(
                    err.localizedMessage ?: "Could not analyze crop photo."
                )
            }
        }
    }

    fun computeSmartMatches(
        requirement: BuyerRequirement,
        listings: List<CropListing>
    ): List<SmartMatchResult> {
        return listings
            .filter { it.status != CropStatus.SOLD.label && it.farmerId != requirement.buyerId }
            .map { listing ->
                var score = 0
                val reasons = mutableListOf<String>()

                val cropMatches = listing.cropName.contains(requirement.cropName, ignoreCase = true) ||
                    requirement.cropName.contains(listing.cropName, ignoreCase = true)
                if (cropMatches) {
                    score += 45
                    reasons += "Exact crop match"
                } else if (AgriConstants.matchesCategory(listing.category, requirement.category, listing.cropName)) {
                    score += 20
                    reasons += "Same category (${listing.category})"
                }

                if (listing.district.equals(requirement.district, ignoreCase = true)) {
                    score += 25
                    reasons += "Same district (${listing.district})"
                } else {
                    score += 8
                    reasons += "Nearby region (${listing.district})"
                }

                if (listing.priceUnit == requirement.priceUnit && listing.pricePerUnit <= requirement.maxPricePerUnit) {
                    score += 20
                    reasons += "Within budget (Rs ${listing.pricePerUnit.toInt()}/${listing.priceUnit})"
                } else if (listing.priceUnit == requirement.priceUnit && listing.pricePerUnit <= requirement.maxPricePerUnit * 1.1) {
                    score += 10
                    reasons += "Near budget"
                }

                if (listing.quantityUnit == requirement.quantityUnit && listing.quantity >= requirement.requiredQuantity) {
                    score += 10
                    reasons += "Full quantity available"
                }

                SmartMatchResult(
                    listing = listing,
                    scorePercent = score.coerceIn(0, 100),
                    reasons = reasons
                )
            }
            .filter { it.scorePercent >= 35 }
            .sortedByDescending { it.scorePercent }
    }

    fun requestAiSmartMatchInsight(requirement: BuyerRequirement, matches: List<SmartMatchResult>) {
        if (matches.isEmpty()) {
            _smartMatchInsightState.value = UiState.Error("No matching listings available to analyze yet.")
            return
        }
        viewModelScope.launch {
            _smartMatchInsightState.value = UiState.Loading
            val res = aiService.explainSmartMatches(requirement, matches.map { it.listing })
            res.onSuccess { text ->
                _smartMatchInsightState.value = UiState.Success(text)
            }.onFailure { err ->
                _smartMatchInsightState.value = UiState.Error(
                    err.localizedMessage ?: "Smart match AI insight unavailable."
                )
            }
        }
    }

    fun requestAiPriceInsight(
        cropName: String,
        district: String,
        askingPricePerQuintal: Double?,
        referenceRecords: List<MarketPriceRecord>
    ) {
        viewModelScope.launch {
            _priceInsightState.value = UiState.Loading
            val account = (userAccountState.value as? UiState.Success)?.data
            val langName = IndiaGeoAndLanguages.findLanguage(account?.preferredLanguage).englishName
            val res = aiService.explainMarketPrice(
                cropName = cropName,
                district = district,
                askingPricePerQuintal = askingPricePerQuintal,
                referenceRecords = referenceRecords,
                languageName = langName
            )
            res.onSuccess { text ->
                _priceInsightState.value = UiState.Success(text)
            }.onFailure { err ->
                _priceInsightState.value = UiState.Error(
                    err.localizedMessage ?: "Market price assistant unavailable."
                )
            }
        }
    }

    // --- Admin Actions ---

    fun adminVerifyUser(userId: String, verified: Boolean) {
        viewModelScope.launch {
            repository.adminSetUserVerification(userId, verified)
                .onSuccess { _actionMessage.value = if (verified) "Profile verified." else "Verification removed." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun adminSuspendUser(userId: String, suspended: Boolean) {
        viewModelScope.launch {
            repository.adminSetUserSuspended(userId, suspended)
                .onSuccess { _actionMessage.value = if (suspended) "Account suspended." else "Account restored." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun adminToggleListingVisibility(listingId: String, visible: Boolean) {
        viewModelScope.launch {
            repository.adminSetListingVisibility(listingId, visible)
                .onSuccess { _actionMessage.value = if (visible) "Listing restored." else "Listing hidden from marketplace." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun adminReviewReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            repository.adminReviewReport(reportId, status, note)
                .onSuccess { _actionMessage.value = "Report marked as $status." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update report." }
        }
    }

    fun adminSeedMarketplaceData() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSeedSampleMarketplace()
                .onSuccess { _actionMessage.value = "Sample crops, buyer requests, and reference prices synced to Firestore." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Seeding failed." }
            _isBusy.value = false
        }
    }
}
