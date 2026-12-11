package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.CropListing
import com.example.data.model.CropStatus
import com.example.data.model.ListingReport
import com.example.data.model.MarketPriceRecord
import com.example.data.model.PricePredictionRecord
import com.example.data.model.PriceSyncLog
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.market.GovernmentMarketApiClient
import com.example.market.GovtSourceHealth
import com.example.market.MarketSyncSettings
import com.example.market.PriceForecastingEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.HarvestGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    users: List<UserAccount>,
    allListings: List<CropListing>,
    reports: List<ListingReport>,
    marketPrices: List<MarketPriceRecord>,
    predictions: List<PricePredictionRecord>,
    syncLogs: List<PriceSyncLog>,
    syncSettings: MarketSyncSettings,
    sourceHealth: List<GovtSourceHealth>,
    isSyncingMarket: Boolean,
    isBusy: Boolean,
    onVerifyUser: (userId: String, verified: Boolean) -> Unit,
    onSuspendUser: (userId: String, suspended: Boolean) -> Unit,
    onToggleListingVisibility: (listingId: String, visible: Boolean) -> Unit,
    onDeleteListing: (listingId: String) -> Unit,
    onReviewReport: (reportId: String, status: String, note: String) -> Unit,
    onSeedSampleData: () -> Unit,
    onTriggerManualMarketSync: () -> Unit,
    onUpdateSyncFrequency: (Int) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var userRoleFilter by remember { mutableStateOf("All") }
    var reportForReview by remember { mutableStateOf<ListingReport?>(null) }
    var adminNoteDraft by remember { mutableStateOf("") }

    val totalSellers = users.count { it.role.equals(UserRole.FARMER.key, ignoreCase = true) }
    val totalBuyers = users.count { it.role.equals(UserRole.BUYER.key, ignoreCase = true) }
    val totalListings = allListings.size
    val availableListings = allListings.count { it.status == CropStatus.AVAILABLE.label }
    val soldListings = allListings.count { it.status == CropStatus.SOLD.label }
    val pendingVerificationUsers = users.filter { it.verificationRequested && !it.verified }
    val pendingReports = reports.filter { it.status == "pending" }
    val officialPricesCount = marketPrices.count { !it.sampleData && it.scope == "official" }
    val failedSyncCount = syncLogs.count { it.syncStatus == "FAILED" }

    val filteredUsers = remember(users, userRoleFilter) {
        when (userRoleFilter) {
            "Sellers" -> users.filter { it.role.equals(UserRole.FARMER.key, ignoreCase = true) }
            "Buyers" -> users.filter { it.role.equals(UserRole.BUYER.key, ignoreCase = true) }
            "Pending" -> users.filter { it.verificationRequested && !it.verified }
            else -> users
        }
    }

    val tabs = listOf(
        "Overview",
        "Users (${users.size})",
        "Listings (${allListings.size})",
        "Reports (${pendingReports.size})",
        "Market Sync"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "FarmLink Operations Console",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }
                                    Text(
                                        "Monitor marketplace health, verify sellers and buyers, moderate reported crops, and monitor government market sync.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onSeedSampleData,
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_seed_sample_button")
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sync Sample Marketplace Data to Cloud")
                                    }
                                }
                            }
                        }

                        item {
                            Text("Marketplace Metrics", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                maxItemsInEachRow = 3,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminKpiCard("Sellers", totalSellers.toString(), ForestGreen, Modifier.weight(1f))
                                AdminKpiCard("Buyers", totalBuyers.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                AdminKpiCard("Total Crops", totalListings.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                                AdminKpiCard("Available", availableListings.toString(), ForestGreen, Modifier.weight(1f))
                                AdminKpiCard("Sold Crops", soldListings.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                AdminKpiCard("Verify Queue", pendingVerificationUsers.size.toString(), HarvestGold, Modifier.weight(1f))
                                AdminKpiCard("Open Reports", pendingReports.size.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                AdminKpiCard("Govt Records", officialPricesCount.toString(), ForestGreen, Modifier.weight(1f))
                            }
                        }

                        item {
                            Text("Pending Verification Requests (${pendingVerificationUsers.size})", style = MaterialTheme.typography.titleMedium)
                        }

                        if (pendingVerificationUsers.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Verification queue clear",
                                    subtitle = "All pending seller and buyer verification requests have been reviewed."
                                )
                            }
                        } else {
                            items(pendingVerificationUsers, key = { it.id }) { user ->
                                AdminUserCard(
                                    user = user,
                                    onVerifyUser = onVerifyUser,
                                    onSuspendUser = onSuspendUser
                                )
                            }
                        }
                    }

                    1 -> {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("All", "Sellers", "Buyers", "Pending").forEach { filter ->
                                    FilterChip(
                                        selected = userRoleFilter == filter,
                                        onClick = { userRoleFilter = filter },
                                        label = { Text(filter) }
                                    )
                                }
                            }
                        }
                        if (filteredUsers.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No matching users",
                                    subtitle = "Registered sellers and buyers will appear here once they complete onboarding."
                                )
                            }
                        } else {
                            items(filteredUsers, key = { it.id }) { user ->
                                AdminUserCard(
                                    user = user,
                                    onVerifyUser = onVerifyUser,
                                    onSuspendUser = onSuspendUser
                                )
                            }
                        }
                    }

                    2 -> {
                        if (allListings.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No listings found",
                                    subtitle = "Crop listings published by sellers or seeded as samples appear here."
                                )
                            }
                        } else {
                            items(allListings, key = { it.id }) { listing ->
                                val isVisible = listing.visibility == "marketplace"
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${listing.cropName} (${listing.variety})",
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    "By ${listing.farmerName} • ${listing.town}, ${listing.district}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isVisible) {
                                                StatusPill(status = listing.status)
                                            } else {
                                                AdminBadgePill(
                                                    text = "Hidden",
                                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                        Text(
                                            "${listing.quantity} ${listing.quantityUnit} • Rs ${listing.pricePerUnit.toInt()}/${listing.priceUnit}" +
                                                if (listing.sampleData) " • Sample" else "",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (!listing.sampleData || listing.createdAt != null) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onToggleListingVisibility(listing.id, !isVisible) },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        if (isVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (isVisible) "Hide" else "Restore")
                                                }
                                                OutlinedButton(
                                                    onClick = { onDeleteListing(listing.id) },
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Delete")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        if (reports.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No reported listings",
                                    subtitle = "Buyer or seller reports flagging suspicious listings will appear here for review."
                                )
                            }
                        } else {
                            items(reports, key = { it.id }) { report ->
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                Text(report.listingCropName, style = MaterialTheme.typography.titleMedium)
                                            }
                                            AdminBadgePill(
                                                text = report.status.replaceFirstChar { it.uppercase() },
                                                containerColor = if (report.status == "pending") MaterialTheme.colorScheme.errorContainer
                                                else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (report.status == "pending") MaterialTheme.colorScheme.onErrorContainer
                                                else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Text("Reason: ${report.reason}", style = MaterialTheme.typography.labelLarge)
                                        if (report.details.isNotBlank()) {
                                            Text(report.details, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            "Reported by ${report.reporterName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!report.adminNote.isNullOrBlank()) {
                                            Text(
                                                "Admin note: ${report.adminNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (report.status == "pending") {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        adminNoteDraft = ""
                                                        reportForReview = report
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Review Report")
                                                }
                                                OutlinedButton(
                                                    onClick = { onToggleListingVisibility(report.listingId, false) },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Hide Listing")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        // Market Sync Monitor Tab
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Government Data & AI Pipeline Monitor", style = MaterialTheme.typography.titleLarge)
                                    }
                                    Text(
                                        text = "API Key Configured: ${if (GovernmentMarketApiClient.isApiKeyConfigured()) "Yes (DATA_GOV_IN_API_KEY)" else "No (Add DATA_GOV_IN_API_KEY in AI Studio Secrets)"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val lastSyncLabel = if (syncSettings.lastSyncEpochMs > 0L) {
                                        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(syncSettings.lastSyncEpochMs))
                                    } else {
                                        "Never"
                                    }
                                    Text(
                                        text = "Last Successful Update: $lastSyncLabel • Status: ${syncSettings.lastSyncStatus}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Button(
                                        onClick = onTriggerManualMarketSync,
                                        enabled = !isSyncingMarket,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_manual_sync_button")
                                    ) {
                                        if (isSyncingMarket) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Syncing Government Sources...")
                                        } else {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Trigger Manual Govt Sync Now")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            FlowRow(
                                maxItemsInEachRow = 3,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminKpiCard("Official Rates", officialPricesCount.toString(), ForestGreen, Modifier.weight(1f))
                                AdminKpiCard("Last Retrieved", syncSettings.lastRecordsRetrieved.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                AdminKpiCard("Dupes Skipped", syncSettings.lastDuplicatesSkipped.toString(), HarvestGold, Modifier.weight(1f))
                                AdminKpiCard("Failed Runs", failedSyncCount.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                AdminKpiCard("AI Forecasts", predictions.size.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                                AdminKpiCard("Freq (Hours)", "${syncSettings.syncFrequencyHours}h", ForestGreen, Modifier.weight(1f))
                            }
                        }

                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Automatic Update Frequency", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "WorkManager checks AGMARKNET / data.gov.in automatically in the background even when the app is closed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(6, 12, 24, 48).forEach { hrs ->
                                            FilterChip(
                                                selected = syncSettings.syncFrequencyHours == hrs,
                                                onClick = { onUpdateSyncFrequency(hrs) },
                                                label = { Text("Every ${hrs}h") }
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Forecast Engine: ${PriceForecastingEngine.MODEL_VERSION} • Min points required: ${PriceForecastingEngine.MIN_REQUIRED_POINTS}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (sourceHealth.isNotEmpty()) {
                            item {
                                Text("Government Source Connectivity", style = MaterialTheme.typography.titleMedium)
                            }
                            items(sourceHealth, key = { it.sourceName }) { src ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(src.sourceName, style = MaterialTheme.typography.titleSmall)
                                            AdminBadgePill(
                                                text = if (src.reachable) "Reachable" else "Unavailable",
                                                containerColor = if (src.reachable) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                                contentColor = if (src.reachable) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        Text(src.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(src.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        item {
                            Text("Sync History & Data Quality Logs (${syncLogs.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        if (syncLogs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No sync runs recorded yet",
                                    subtitle = "Trigger a manual sync above or wait for the scheduled daily WorkManager job."
                                )
                            }
                        } else {
                            items(syncLogs, key = { it.id.ifBlank { "${it.sourceName}_${it.lastSyncTime?.seconds}" } }) { log ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(log.sourceName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            AdminBadgePill(
                                                text = log.syncStatus,
                                                containerColor = if (log.syncStatus == "SUCCESS") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = if (log.syncStatus == "SUCCESS") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                        val timeStr = log.lastSyncTime?.let {
                                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(it.seconds * 1000L))
                                        } ?: "Recent"
                                        Text(
                                            text = "Records: ${log.recordsRetrieved} • Duplicates skipped: ${log.duplicatesSkipped} • $timeStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (log.errorMessage.isNotBlank()) {
                                            Text(log.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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

    reportForReview?.let { report ->
        AlertDialog(
            onDismissRequest = { reportForReview = null },
            title = { Text("Review Report: ${report.listingCropName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reason: ${report.reason}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = adminNoteDraft,
                        onValueChange = { adminNoteDraft = it },
                        label = { Text("Resolution note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReviewReport(report.id, "reviewed", adminNoteDraft)
                    reportForReview = null
                }) {
                    Text("Mark Reviewed")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onReviewReport(report.id, "dismissed", adminNoteDraft)
                        reportForReview = null
                    }) {
                        Text("Dismiss")
                    }
                    TextButton(onClick = { reportForReview = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.widthIn(min = 100.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminUserCard(
    user: UserAccount,
    onVerifyUser: (String, Boolean) -> Unit,
    onSuspendUser: (String, Boolean) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                    val displayRole = UserRole.fromKey(user.role).label
                    Text(
                        "$displayRole • ${user.town}, ${user.district}, ${user.state}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (user.email.isNotBlank()) {
                        Text(user.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (user.verified) {
                    VerifiedBadge()
                } else if (user.verificationRequested) {
                    AdminBadgePill(
                        text = "Requested",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            if (user.suspended) {
                AdminBadgePill(
                    text = "Suspended",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onVerifyUser(user.userId.ifBlank { user.id }, !user.verified) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (user.verified) "Unverify" else "Approve Verify")
                }
                OutlinedButton(
                    onClick = { onSuspendUser(user.userId.ifBlank { user.id }, !user.suspended) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (user.suspended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (user.suspended) "Restore" else "Suspend")
                }
            }
        }
    }
}

@Composable
private fun AdminBadgePill(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(color = containerColor, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
