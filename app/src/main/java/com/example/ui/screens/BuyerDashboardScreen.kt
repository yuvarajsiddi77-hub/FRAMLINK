package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AgriConstants
import com.example.data.model.BuyerRequirement
import com.example.data.model.CropListing
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryStatus
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.LocalizedUiStrings
import com.example.data.model.MarketPriceRecord
import com.example.data.model.NotificationItem
import com.example.data.model.PriceAlertRecord
import com.example.data.model.SavedListing
import com.example.data.model.SmartMatchResult
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.market.ForecastComputationResult
import com.example.market.MarketSyncSettings
import com.example.ui.components.CropCategoryProductPicker
import com.example.ui.components.CropListingCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SelectableLocationFieldWithPicker
import com.example.ui.components.formatQty

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuyerDashboardScreen(
    userAccount: UserAccount?,
    strings: LocalizedUiStrings,
    allListings: List<CropListing>,
    buyerRequirements: List<BuyerRequirement>,
    myEnquiries: List<Enquiry>,
    savedListings: List<SavedListing>,
    notifications: List<NotificationItem>,
    marketPrices: List<MarketPriceRecord>,
    priceAlerts: List<PriceAlertRecord>,
    syncSettings: MarketSyncSettings,
    isSyncingMarket: Boolean,
    forecastResult: ForecastComputationResult?,
    forecastExplanationState: UiState<String>?,
    isBusy: Boolean,
    smartMatchInsightState: UiState<String>?,
    computeMatches: (BuyerRequirement, List<CropListing>) -> List<SmartMatchResult>,
    onPostRequirement: (
        cropName: String,
        category: String,
        qty: Double,
        qtyUnit: String,
        maxPrice: Double,
        priceUnit: String,
        grade: String,
        district: String,
        town: String,
        notes: String
    ) -> Unit,
    onRequestAiMatchInsight: (BuyerRequirement, List<SmartMatchResult>) -> Unit,
    onSyncMarketNow: (state: String?, crop: String?) -> Unit,
    onAnalyzeForecast: (
        commodity: String,
        state: String?,
        district: String?,
        mandi: String?,
        targetDate: String,
        displayUnit: String,
        includeSampleRef: Boolean
    ) -> Unit,
    onCreatePriceAlert: (
        commodity: String,
        state: String,
        district: String,
        targetPrice: Double,
        priceUnit: String,
        condition: String
    ) -> Unit,
    onTogglePriceAlert: (alertId: String, enabled: Boolean) -> Unit,
    onDeletePriceAlert: (alertId: String) -> Unit,
    onViewCropDetail: (CropListing) -> Unit,
    onToggleSave: (CropListing, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPostReqSheet by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }

    val savedIds = remember(savedListings) { savedListings.map { it.listingId }.toSet() }
    val savedCropListings = remember(allListings, savedIds) {
        allListings.filter { it.id in savedIds }
    }
    val myRequirements = remember(buyerRequirements, userAccount) {
        val uid = userAccount?.userId
        val mine = buyerRequirements.filter { it.buyerId == uid }
        mine.ifEmpty { buyerRequirements.take(2) }
    }
    val unreadAlerts = notifications.count { !it.read }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.buyerHubTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${myEnquiries.size} enquiries • ${savedCropListings.size} saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showAlertsSheet = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        if (unreadAlerts > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text("$unreadAlerts")
                        }
                    }
                    Button(
                        onClick = { showPostReqSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_requirement_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.postNeedButton)
                    }
                }
            }

            // Replaced "Alerts & Prices" tab with "Market Live Price"
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.smartMatchTab, maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.enquiriesTab, maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.savedTab, maxLines = 1) })
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(strings.marketLivePrice, maxLines = 1) },
                    modifier = Modifier.testTag("buyer_tab_market_live_price")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (myRequirements.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Post your crop requirement",
                                    subtitle = "Tell sellers what crop, quantity, and budget you need for automatic Smart Crop Matching."
                                )
                            }
                        } else {
                            items(myRequirements, key = { it.id }) { req ->
                                val matches = remember(req, allListings) { computeMatches(req, allListings) }
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Need: ${req.cropName}",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Text(
                                                    text = "${matches.size} match(es)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${formatQty(req.requiredQuantity)} ${req.quantityUnit} • Max ₹${req.maxPricePerUnit.toInt()}/${req.priceUnit} • ${req.district}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (matches.isNotEmpty()) {
                                            matches.take(3).forEach { m ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                    shape = MaterialTheme.shapes.medium,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onViewCropDetail(m.listing) }
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = "${m.listing.cropName} (${m.listing.town})",
                                                                style = MaterialTheme.typography.titleSmall
                                                            )
                                                            Text(
                                                                text = "${m.scorePercent}% Match",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                        Text(
                                                            text = "₹${m.listing.pricePerUnit.toInt()}/${m.listing.priceUnit} • ${m.reasons.joinToString(" • ")}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onRequestAiMatchInsight(req, matches) },
                                                modifier = Modifier.testTag("ai_match_advisor_${req.id}")
                                            ) {
                                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("AI Match Advisor")
                                            }
                                        }
                                    }
                                }
                            }
                            if (smartMatchInsightState != null) {
                                item {
                                    Card(
                                        shape = MaterialTheme.shapes.large,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("AI Smart Match Guidance", style = MaterialTheme.typography.titleSmall)
                                            when (smartMatchInsightState) {
                                                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                                is UiState.Success -> Text(smartMatchInsightState.data, style = MaterialTheme.typography.bodySmall)
                                                is UiState.Error -> ErrorBanner(smartMatchInsightState.message)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (myEnquiries.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No enquiries sent yet",
                                    subtitle = "Open any crop listing and send an enquiry to request seller contact details."
                                )
                            }
                        } else {
                            items(myEnquiries, key = { it.id }) { enq ->
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(enq.cropName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = EnquiryStatus.fromKey(enq.status).label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = when (EnquiryStatus.fromKey(enq.status)) {
                                                    EnquiryStatus.ACCEPTED -> MaterialTheme.colorScheme.primary
                                                    EnquiryStatus.REJECTED -> MaterialTheme.colorScheme.error
                                                    EnquiryStatus.PENDING -> MaterialTheme.colorScheme.tertiary
                                                }
                                            )
                                        }
                                        Text("Seller: ${enq.farmerName}", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Requested ${formatQty(enq.requestedQuantity)} ${enq.quantityUnit} @ ₹${enq.offeredPrice.toInt()}/${enq.priceUnit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (enq.status == EnquiryStatus.ACCEPTED.key && !enq.farmerContactPhone.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = MaterialTheme.shapes.medium
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    Column {
                                                        Text("Approved Contact: ${enq.farmerContactPhone}", style = MaterialTheme.typography.titleSmall)
                                                        if (!enq.farmerReply.isNullOrBlank()) {
                                                            Text(enq.farmerReply, style = MaterialTheme.typography.bodySmall)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (savedCropListings.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No saved crops yet",
                                    subtitle = "Tap the bookmark icon on any crop listing to shortlist it here."
                                )
                            }
                        } else {
                            items(savedCropListings, key = { it.id }) { listing ->
                                CropListingCard(
                                    listing = listing,
                                    isSaved = true,
                                    onToggleSave = { onToggleSave(listing, true) },
                                    onViewDetails = { onViewCropDetail(listing) },
                                    viewDetailsLabel = strings.viewDetailsButton
                                )
                            }
                        }
                    }

                    3 -> {
                        item {
                            MarketLivePricePanel(
                                marketPrices = marketPrices,
                                priceAlerts = priceAlerts,
                                syncSettings = syncSettings,
                                isSyncing = isSyncingMarket,
                                forecastResult = forecastResult,
                                forecastExplanationState = forecastExplanationState,
                                defaultState = userAccount?.state ?: "Andhra Pradesh",
                                defaultDistrict = userAccount?.district ?: "Guntur",
                                onSyncNow = onSyncMarketNow,
                                onAnalyzeForecast = onAnalyzeForecast,
                                onCreatePriceAlert = onCreatePriceAlert,
                                onTogglePriceAlert = onTogglePriceAlert,
                                onDeletePriceAlert = onDeletePriceAlert
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showAlertsSheet) {
        ModalBottomSheet(onDismissRequest = { showAlertsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Crop Availability & Price Alerts", style = MaterialTheme.typography.headlineSmall)
                if (notifications.isEmpty()) {
                    EmptyStateCard(
                        title = "No alerts yet",
                        subtitle = "Post a crop requirement or set a price alert in Market Live Price to receive notifications."
                    )
                } else {
                    notifications.forEach { notif ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMarkNotificationRead(notif.id) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.read) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    Text(notif.body, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showPostReqSheet) {
        var cropName by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Grains and Cereals") }
        var qtyText by remember { mutableStateOf("50") }
        var qtyUnit by remember { mutableStateOf("quintals") }
        var maxPriceText by remember { mutableStateOf("2500") }
        var priceUnit by remember { mutableStateOf("quintal") }
        var grade by remember { mutableStateOf(AgriConstants.QUALITY_GRADES.first()) }
        var district by remember { mutableStateOf(userAccount?.district?.ifBlank { "Guntur" } ?: "Guntur") }
        var town by remember { mutableStateOf(userAccount?.town ?: "") }
        var notes by remember { mutableStateOf("") }
        var localError by remember { mutableStateOf<String?>(null) }

        val buyerState = userAccount?.state?.ifBlank { "Andhra Pradesh" } ?: "Andhra Pradesh"
        val districtList = remember(buyerState) {
            IndiaGeoAndLanguages.districtsPrioritizedForState(buyerState)
        }
        val townList = remember(district, buyerState) {
            IndiaGeoAndLanguages.townsForDistrict(district, buyerState)
        }

        ModalBottomSheet(onDismissRequest = { showPostReqSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Post Buyer Crop Requirement", style = MaterialTheme.typography.headlineSmall)
                if (localError != null) ErrorBanner(localError!!)

                CropCategoryProductPicker(
                    selectedCategory = category,
                    selectedCropName = cropName,
                    onCategorySelected = { category = it },
                    onProductSelected = { cat, prod ->
                        category = cat
                        cropName = prod
                    },
                    title = "Crop Category & Quick Pick"
                )

                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it },
                    label = { Text("Crop Needed * (e.g., Paddy, Tomato, Mango)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Qty ($qtyUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = { maxPriceText = it },
                        label = { Text("Max ₹/$priceUnit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                SelectableLocationFieldWithPicker(
                    value = district,
                    onValueChange = { district = it },
                    label = "District *",
                    pickerTitle = "Select District",
                    options = districtList,
                    pickerTestTag = "buyer_req_district_picker_button",
                    searchHint = "Search any district...",
                    modifier = Modifier.testTag("buyer_req_district_input")
                )
                SelectableLocationFieldWithPicker(
                    value = town,
                    onValueChange = { town = it },
                    label = "Delivery / Hub Village or Town",
                    pickerTitle = "Select Village / Town",
                    options = townList,
                    pickerTestTag = "buyer_req_town_picker_button",
                    searchHint = "Search village or town...",
                    modifier = Modifier.testTag("buyer_req_town_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Quality / Pickup notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val q = qtyText.toDoubleOrNull()
                        val p = maxPriceText.toDoubleOrNull()
                        when {
                            cropName.trim().length < 2 -> localError = "Enter crop name."
                            q == null || q <= 0 -> localError = "Enter valid quantity."
                            p == null || p <= 0 -> localError = "Enter valid max price."
                            else -> {
                                onPostRequirement(cropName, category, q, qtyUnit, p, priceUnit, grade, district, town, notes)
                                showPostReqSheet = false
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Post Requirement")
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun MarketPriceExplorerCard(
    marketPrices: List<MarketPriceRecord>,
    priceInsightState: UiState<String>?,
    onRequestAiPriceInsight: (crop: String, district: String, records: List<MarketPriceRecord>) -> Unit,
) {
    var selectedDistrict by remember { mutableStateOf("All") }
    val filtered = remember(marketPrices, selectedDistrict) {
        if (selectedDistrict == "All") marketPrices
        else marketPrices.filter { it.district.equals(selectedDistrict, ignoreCase = true) }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text("Market Price Assistant", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "Official synced prices are labeled Govt Official; offline benchmarks are labeled Sample Reference.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            filtered.take(10).forEach { mp ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${mp.cropName} (${mp.variety})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "₹${mp.modalPricePerQuintal.toInt()}/qtl",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${mp.mandi}, ${mp.district} • Range ₹${mp.minPricePerQuintal.toInt()}–₹${mp.maxPricePerQuintal.toInt()}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Source: ${mp.source} • Date: ${mp.recordedDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { onRequestAiPriceInsight("All Crops", selectedDistrict, filtered) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ask AI Market Price Advisor")
            }
            when (priceInsightState) {
                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                is UiState.Success -> Text(priceInsightState.data, style = MaterialTheme.typography.bodySmall)
                is UiState.Error -> ErrorBanner(priceInsightState.message)
                null -> Unit
            }
        }
    }
}
