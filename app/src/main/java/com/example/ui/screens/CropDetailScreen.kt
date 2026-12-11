package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CropListing
import com.example.data.model.MarketPriceRecord
import com.example.data.model.UiState
import com.example.ui.components.CropThumbnail
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatListingDate
import com.example.ui.components.formatQty

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropDetailScreen(
    listing: CropListing,
    currentUserId: String,
    isSaved: Boolean,
    isBusy: Boolean,
    marketPrices: List<MarketPriceRecord>,
    priceInsightState: UiState<String>?,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onSendEnquiry: (qty: Double, offeredPrice: Double, message: String, contactNote: String) -> Unit,
    onReportListing: (reason: String, details: String) -> Unit,
    onRequestPriceInsight: (List<MarketPriceRecord>) -> Unit,
) {
    var showEnquirySheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val matchingPrices = remember(listing, marketPrices) {
        marketPrices.filter { mp ->
            listing.cropName.contains(mp.cropName, ignoreCase = true) ||
                mp.cropName.contains(listing.cropName.split(" ").first(), ignoreCase = true) ||
                mp.district.equals(listing.district, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listing.cropName, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_save_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save crop"
                        )
                    }
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_report_button")
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report listing")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val photos = listing.imageTokens.ifEmpty { listOf("asset:${listing.category.lowercase()}") }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(photos) { token ->
                        CropThumbnail(
                            token = token,
                            category = listing.category,
                            contentDescription = "${listing.cropName} photograph",
                            modifier = Modifier
                                .size(width = 280.dp, height = 200.dp)
                                .clip(MaterialTheme.shapes.large)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(listing.cropName, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${listing.variety} • ${listing.category}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(status = listing.status)
                }

                if (listing.sampleData) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = "Sample Listing for marketplace demonstration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Price & Quantity Highlight Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Expected Price", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "₹${listing.pricePerUnit.toInt()} / ${listing.priceUnit}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Available Quantity", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${formatQty(listing.quantity)} ${listing.quantityUnit}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // Crop Specifications
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Crop Details", style = MaterialTheme.typography.titleMedium)
                        SpecRow("Quality Grade", listing.qualityGrade)
                        SpecRow("Harvest Date", listing.harvestDate)
                        SpecRow("Available From", listing.availableFrom)
                        SpecRow("Listed On", formatListingDate(listing.createdAt, listing.availableFrom))
                        SpecRow(
                            "Transportation",
                            if (listing.transportAvailable) "Seller can arrange local transport" else "Buyer arranges pickup"
                        )
                        Text(
                            text = listing.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Farmer Info & Privacy Guard
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Seller Information", style = MaterialTheme.typography.titleMedium)
                            if (listing.farmerVerified) VerifiedBadge()
                        }
                        Text(listing.farmerName, style = MaterialTheme.typography.titleSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("${listing.town}, ${listing.district}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Phone number is protected and revealed only after the seller approves your enquiry.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Market Price Assistant
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text("Reference Market Price Assistant", style = MaterialTheme.typography.titleMedium)
                        }
                        if (matchingPrices.isEmpty()) {
                            Text(
                                text = "No reference mandi record matched for this crop/district.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            matchingPrices.take(2).forEach { mp ->
                                Text(
                                    text = "${mp.mandi}: ₹${mp.minPricePerQuintal.toInt()} – ₹${mp.maxPricePerQuintal.toInt()}/qtl (Modal ₹${mp.modalPricePerQuintal.toInt()})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = "Source: ${mp.source} • Date: ${mp.recordedDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onRequestPriceInsight(matchingPrices) },
                            modifier = Modifier.testTag("detail_ai_price_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI Price Fairness Check")
                        }
                        when (priceInsightState) {
                            is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            is UiState.Success -> Text(priceInsightState.data, style = MaterialTheme.typography.bodySmall)
                            is UiState.Error -> ErrorBanner(priceInsightState.message)
                            null -> Unit
                        }
                    }
                }

                // Enquiry Action
                if (listing.farmerId != currentUserId) {
                    Button(
                        onClick = { showEnquirySheet = true },
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("send_enquiry_open_button")
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Send Enquiry & Request Contact", style = MaterialTheme.typography.titleMedium)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showEnquirySheet) {
        var qtyText by remember { mutableStateOf(formatQty(listing.quantity.coerceAtMost(20.0))) }
        var priceText by remember { mutableStateOf(listing.pricePerUnit.toInt().toString()) }
        var message by remember { mutableStateOf("Interested in purchasing this harvest. Please share contact details to discuss pickup and payment.") }
        var contactNote by remember { mutableStateOf("") }
        var localError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showEnquirySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Send Enquiry to ${listing.farmerName}", style = MaterialTheme.typography.headlineSmall)
                if (localError != null) ErrorBanner(localError!!)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Qty (${listing.quantityUnit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Offer (₹/${listing.priceUnit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message to Seller *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactNote,
                    onValueChange = { contactNote = it },
                    label = { Text("Preferred callback time / transport note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val qty = qtyText.toDoubleOrNull()
                        val price = priceText.toDoubleOrNull()
                        when {
                            qty == null || qty <= 0.0 -> localError = "Enter a valid quantity."
                            price == null || price <= 0.0 -> localError = "Enter a valid offered price."
                            message.trim().length < 2 -> localError = "Please enter a message."
                            else -> {
                                onSendEnquiry(qty, price, message, contactNote)
                                showEnquirySheet = false
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_send_enquiry_button")
                ) {
                    Text("Submit Enquiry")
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showReportDialog) {
        val reasons = listOf("Misleading price/quantity", "Duplicate or spam", "Suspicious account", "Crop already sold")
        var selectedReason by remember { mutableStateOf(reasons.first()) }
        var details by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reasons.forEach { r ->
                        FilterChip(
                            selected = selectedReason == r,
                            onClick = { selectedReason = r },
                            label = { Text(r) }
                        )
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Additional details") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportListing(selectedReason, details)
                    showReportDialog = false
                }) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
    }
}
