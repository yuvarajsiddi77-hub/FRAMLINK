package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.ai.ParsedCropDraft
import com.example.ai.PhotoAssistResult
import com.example.data.model.AppLanguage
import com.example.data.model.BuyerRequirement
import com.example.data.model.CropListing
import com.example.data.model.CropStatus
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryStatus
import com.example.data.model.LocalizedUiStrings
import com.example.data.model.MarketPriceRecord
import com.example.data.model.PriceAlertRecord
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.market.ForecastComputationResult
import com.example.market.MarketSyncSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatQty

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FarmerDashboardScreen(
    userAccount: UserAccount?,
    strings: LocalizedUiStrings,
    preferredLanguage: AppLanguage,
    myListings: List<CropListing>,
    incomingEnquiries: List<Enquiry>,
    buyerRequirements: List<BuyerRequirement>,
    marketPrices: List<MarketPriceRecord>,
    priceAlerts: List<PriceAlertRecord>,
    syncSettings: MarketSyncSettings,
    isSyncingMarket: Boolean,
    forecastResult: ForecastComputationResult?,
    forecastExplanationState: UiState<String>?,
    isBusy: Boolean,
    voiceParseState: UiState<ParsedCropDraft>?,
    photoAssistState: UiState<PhotoAssistResult>?,
    onPublishOrUpdateListing: (
        existingId: String?,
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
        imageTokens: List<String>
    ) -> Unit,
    onUpdateStatus: (listingId: String, newStatus: String) -> Unit,
    onDeleteListing: (listingId: String) -> Unit,
    onRespondEnquiry: (enquiry: Enquiry, accept: Boolean, replyMessage: String) -> Unit,
    onParseVoiceText: (String) -> Unit,
    onAnalyzePhoto: (Bitmap) -> Unit,
    onClearAiStates: () -> Unit,
    onLookupMarketSuggestion: (cropName: String, district: String, priceUnit: String) -> MarketPriceRecord?,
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
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<CropListing?>(null) }

    val nearbyBuyers = remember(myListings, buyerRequirements, userAccount) {
        val myDistrict = userAccount?.district.orEmpty()
        val myCategories = myListings.map { it.category.lowercase() }.toSet()
        buyerRequirements.filter { it.status == "Open" && it.buyerId != userAccount?.userId }
            .sortedByDescending { req ->
                var score = 0
                if (req.district.equals(myDistrict, ignoreCase = true)) score += 2
                if (req.category.lowercase() in myCategories) score += 2
                score
            }
    }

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
                    Text(strings.sellerDashboardTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${myListings.size} listings • ${incomingEnquiries.count { it.status == EnquiryStatus.PENDING.key }} pending enquiries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingListing = null
                        showAddSheet = true
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("seller_new_listing_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sellCropButton)
                }
            }

            // Tab labels cleanly without numeric counts, with Market Live Price beside Buyers
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.myCropsTab, maxLines = 1) },
                    modifier = Modifier.testTag("seller_tab_my_crops")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.enquiriesTab, maxLines = 1) },
                    modifier = Modifier.testTag("seller_tab_enquiries")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.buyersTab, maxLines = 1) },
                    modifier = Modifier.testTag("seller_tab_buyers")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(strings.marketLivePrice, maxLines = 1) },
                    modifier = Modifier.testTag("seller_tab_market_live_price")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (myListings.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No crop listings published yet",
                                    subtitle = "Tap '${strings.sellCropButton}' above and use voice or photos to list your harvest in seconds."
                                )
                            }
                        } else {
                            items(myListings, key = { it.id }) { listing ->
                                FarmerListingManageCard(
                                    listing = listing,
                                    onUpdateStatus = { newStatus -> onUpdateStatus(listing.id, newStatus) },
                                    onEdit = {
                                        editingListing = listing
                                        showAddSheet = true
                                    },
                                    onDelete = { onDeleteListing(listing.id) }
                                )
                            }
                        }
                    }
                    1 -> {
                        if (incomingEnquiries.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No buyer enquiries yet",
                                    subtitle = "When buyers request your crop or contact details, you can approve or decline them here."
                                )
                            }
                        } else {
                            items(incomingEnquiries, key = { it.id }) { enquiry ->
                                FarmerEnquiryCard(
                                    enquiry = enquiry,
                                    isBusy = isBusy,
                                    onRespond = { accept, reply -> onRespondEnquiry(enquiry, accept, reply) }
                                )
                            }
                        }
                    }
                    2 -> {
                        if (nearbyBuyers.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No open buyer requirements",
                                    subtitle = "Open buyer crop requirements matching your region and crops appear here."
                                )
                            }
                        } else {
                            items(nearbyBuyers, key = { it.id }) { req ->
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.PersonSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text(req.buyerName, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text(
                                            text = "Looking for ${formatQty(req.requiredQuantity)} ${req.quantityUnit} of ${req.cropName}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Budget up to ₹${req.maxPricePerUnit.toInt()}/${req.priceUnit} • ${req.preferredGrade}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                            Text("${req.town}, ${req.district}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (req.notes.isNotBlank()) {
                                            Text(req.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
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

    if (showAddSheet) {
        AddEditListingSheet(
            editingListing = editingListing,
            defaultState = userAccount?.state ?: "Andhra Pradesh",
            defaultDistrict = userAccount?.district ?: "Guntur",
            defaultTown = userAccount?.town ?: "",
            preferredLanguage = preferredLanguage,
            isBusy = isBusy,
            voiceParseState = voiceParseState,
            photoAssistState = photoAssistState,
            onLookupMarketSuggestion = onLookupMarketSuggestion,
            onDismiss = { showAddSheet = false },
            onParseVoiceText = onParseVoiceText,
            onAnalyzePhotoUri = onAnalyzePhoto,
            onClearAiStates = onClearAiStates,
            onSave = { cropName, variety, category, qty, qtyUnit, price, priceUnit, grade, harvest, avail, dist, town, desc, transport, status, imgs ->
                onPublishOrUpdateListing(
                    editingListing?.id, cropName, variety, category, qty, qtyUnit, price, priceUnit,
                    grade, harvest, avail, dist, town, desc, transport, status, imgs
                )
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FarmerListingManageCard(
    listing: CropListing,
    onUpdateStatus: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(listing.cropName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${formatQty(listing.quantity)} ${listing.quantityUnit} • ₹${listing.pricePerUnit.toInt()}/${listing.priceUnit} • ${listing.town}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(status = listing.status)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CropStatus.entries.forEach { st ->
                    FilterChip(
                        selected = listing.status == st.label,
                        onClick = { onUpdateStatus(st.label) },
                        label = { Text(st.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete listing", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun FarmerEnquiryCard(
    enquiry: Enquiry,
    isBusy: Boolean,
    onRespond: (accept: Boolean, reply: String) -> Unit,
) {
    var replyText by remember(enquiry.id) { mutableStateOf("") }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(enquiry.cropName, style = MaterialTheme.typography.titleMedium)
                Surface(
                    color = when (EnquiryStatus.fromKey(enquiry.status)) {
                        EnquiryStatus.ACCEPTED -> MaterialTheme.colorScheme.primaryContainer
                        EnquiryStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                        EnquiryStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = EnquiryStatus.fromKey(enquiry.status).label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text("From Buyer: ${enquiry.buyerName}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(
                text = "Requested ${formatQty(enquiry.requestedQuantity)} ${enquiry.quantityUnit} • Offered ₹${enquiry.offeredPrice.toInt()}/${enquiry.priceUnit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(enquiry.message, style = MaterialTheme.typography.bodyMedium)
            if (!enquiry.buyerContactNote.isNullOrBlank()) {
                Text("Note: ${enquiry.buyerContactNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (enquiry.status == EnquiryStatus.PENDING.key) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Reply message (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onRespond(false, replyText) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Decline")
                    }
                    Button(
                        onClick = { onRespond(true, replyText) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accept_enquiry_${enquiry.id}")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve & Share Phone")
                    }
                }
            } else if (!enquiry.farmerReply.isNullOrBlank()) {
                Text("Your reply: ${enquiry.farmerReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
