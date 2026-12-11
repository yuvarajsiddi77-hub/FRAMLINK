package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AgriConstants
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.MarketPriceRecord
import com.example.data.model.PriceAlertRecord
import com.example.data.model.UiState
import com.example.market.ForecastComputationResult
import com.example.market.GovernmentMarketApiClient
import com.example.market.MarketSyncSettings
import com.example.market.PriceForecastingEngine
import com.example.market.PriceUnitConverter
import com.example.ui.components.CropCategoryProductPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SelectableLocationFieldWithPicker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MarketLivePricePanel(
    marketPrices: List<MarketPriceRecord>,
    priceAlerts: List<PriceAlertRecord>,
    syncSettings: MarketSyncSettings,
    isSyncing: Boolean,
    forecastResult: ForecastComputationResult?,
    forecastExplanationState: UiState<String>?,
    defaultState: String,
    defaultDistrict: String,
    onSyncNow: (state: String?, crop: String?) -> Unit,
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
    val context = LocalContext.current

    val cropSuggestions = remember(marketPrices) {
        val defaults = listOf(
            "Paddy", "Spinach", "Tomato", "Red Chilli", "Mango", "Turmeric",
            "Onion", "Black Gram (Urad)", "Red Gram (Toor Dal)", "Groundnut", "Maize", "Rose"
        )
        (defaults + marketPrices.map { it.cropName }).distinct()
    }

    var selectedCategory by remember { mutableStateOf(AgriConstants.MAIN_CROP_CATEGORY_NAMES.first()) }
    var selectedCrop by remember { mutableStateOf(cropSuggestions.firstOrNull() ?: "Paddy") }
    var selectedState by remember(defaultState) { mutableStateOf(defaultState.ifBlank { "All States" }) }
    var stateExpanded by remember { mutableStateOf(false) }
    var selectedDistrict by remember(defaultDistrict) { mutableStateOf(defaultDistrict.ifBlank { "All Districts" }) }
    var selectedMandi by remember { mutableStateOf("All Mandis") }
    var displayUnit by remember { mutableStateOf("quintal") }
    var targetHorizonDays by remember { mutableStateOf(7) }
    var targetDate by remember { mutableStateOf(PriceForecastingEngine.addDaysIso(PriceForecastingEngine.todayIso(), 7)) }
    var lotQtyText by remember { mutableStateOf("10") }
    var includeSampleRef by remember { mutableStateOf(true) }

    // Price Alert form state
    var showAlertForm by remember { mutableStateOf(false) }
    var alertTargetPriceText by remember { mutableStateOf("") }
    var alertCondition by remember { mutableStateOf("ABOVE_TARGET") }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional local notifications */ }

    LaunchedEffect(selectedCrop, selectedState, selectedDistrict, selectedMandi, targetDate, displayUnit, includeSampleRef, marketPrices) {
        onAnalyzeForecast(
            selectedCrop,
            selectedState.takeIf { it != "All States" },
            selectedDistrict.takeIf { it != "All Districts" },
            selectedMandi.takeIf { it != "All Mandis" },
            targetDate,
            displayUnit,
            includeSampleRef
        )
    }

    val officialRecords = remember(marketPrices) { marketPrices.filter { !it.sampleData && it.scope == "official" } }
    val matchingRecords = remember(marketPrices, selectedCrop, selectedState, selectedDistrict, selectedMandi) {
        marketPrices.filter { rec ->
            val cropOk = PriceForecastingEngine.matchesCommodity(rec.cropName, selectedCrop)
            val stateOk = selectedState == "All States" || rec.state.equals(selectedState, ignoreCase = true)
            val distOk = selectedDistrict == "All Districts" || rec.district.equals(selectedDistrict, ignoreCase = true)
            val mandiOk = selectedMandi == "All Mandis" || rec.mandi.equals(selectedMandi, ignoreCase = true)
            cropOk && stateOk && distOk && mandiOk
        }
    }
    val mandiChoices = remember(marketPrices, selectedState, selectedDistrict) {
        val dynamic = marketPrices
            .filter {
                (selectedState == "All States" || it.state.equals(selectedState, ignoreCase = true)) &&
                    (selectedDistrict == "All Districts" || it.district.equals(selectedDistrict, ignoreCase = true))
            }
            .map { it.mandi }
            .distinct()
        listOf("All Mandis") + dynamic
    }
    val districtChoices = remember(selectedState, defaultState) {
        val refState = selectedState.takeIf { it != "All States" } ?: defaultState
        val base = IndiaGeoAndLanguages.districtsPrioritizedForState(refState)
        listOf("All Districts") + base
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Official Government Sync Banner
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = if (officialRecords.isNotEmpty()) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                }
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (officialRecords.isNotEmpty()) Icons.Filled.Verified else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Official Govt Market Feed (AGMARKNET / data.gov.in)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            val lastSyncText = if (syncSettings.lastSyncEpochMs > 0L) {
                                val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                "Last synced: ${sdf.format(Date(syncSettings.lastSyncEpochMs))} (${syncSettings.lastSyncStatus})"
                            } else {
                                "Sync Status: ${syncSettings.lastSyncStatus}"
                            }
                            Text(
                                text = lastSyncText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onSyncNow(
                                selectedState.takeIf { it != "All States" },
                                selectedCrop
                            )
                        },
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("market_live_sync_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh government prices", modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSyncing) "Syncing" else "Sync")
                    }
                }

                if (!GovernmentMarketApiClient.isApiKeyConfigured()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = "Live official sync requires DATA_GOV_IN_API_KEY in AI Studio Secrets. Official prices are never invented; sample reference benchmarks below are explicitly tagged.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (syncSettings.lastErrorMessage.isNotBlank() && syncSettings.lastSyncStatus != "SUCCESS") {
                    Text(
                        text = "Last sync note: ${syncSettings.lastErrorMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // 2. Commodity, Location, Date & Unit Selectors
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Crop, Mandi & Forecast Target", style = MaterialTheme.typography.titleMedium)

                CropCategoryProductPicker(
                    selectedCategory = selectedCategory,
                    selectedCropName = selectedCrop,
                    onCategorySelected = { selectedCategory = it },
                    onProductSelected = { cat, prod ->
                        selectedCategory = cat
                        selectedCrop = prod
                    },
                    title = "Select Crop Type & Product"
                )

                OutlinedTextField(
                    value = selectedCrop,
                    onValueChange = { selectedCrop = it },
                    label = { Text("Crop / Commodity") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("market_crop_input")
                )

                // State Dropdown
                ExposedDropdownMenuBox(
                    expanded = stateExpanded,
                    onExpandedChange = { stateExpanded = !stateExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedState,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("State") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = stateExpanded,
                        onDismissRequest = { stateExpanded = false }
                    ) {
                        (listOf("All States") + IndiaGeoAndLanguages.ALL_STATES).forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st) },
                                onClick = {
                                    selectedState = st
                                    selectedDistrict = "All Districts"
                                    selectedMandi = "All Mandis"
                                    stateExpanded = false
                                }
                            )
                        }
                    }
                }

                SelectableLocationFieldWithPicker(
                    value = selectedDistrict,
                    onValueChange = {
                        selectedDistrict = it
                        selectedMandi = "All Mandis"
                    },
                    label = "District",
                    pickerTitle = "Select District",
                    options = districtChoices,
                    pickerTestTag = "market_district_picker_button",
                    searchHint = "Search any district...",
                    onOptionSelected = { selectedMandi = "All Mandis" },
                    modifier = Modifier.testTag("market_district_input")
                )

                if (mandiChoices.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mandiChoices) { mandi ->
                            FilterChip(
                                selected = selectedMandi == mandi,
                                onClick = { selectedMandi = mandi },
                                label = { Text(mandi) }
                            )
                        }
                    }
                }

                // Unit & Quantity Conversion Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Price Unit", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AgriConstants.MARKET_DISPLAY_UNITS.forEach { u ->
                                FilterChip(
                                    selected = displayUnit == u,
                                    onClick = { displayUnit = u },
                                    label = { Text("₹/$u") }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = lotQtyText,
                        onValueChange = { lotQtyText = it },
                        label = { Text("Lot Qty ($displayUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }

                // Forecast Target Date Horizon
                Text("Forecast Target Date: $targetDate", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = targetHorizonDays == days,
                            onClick = {
                                targetHorizonDays = days
                                targetDate = PriceForecastingEngine.addDaysIso(PriceForecastingEngine.todayIso(), days)
                            },
                            label = { Text("+$days Days") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Use sample reference benchmarks when offline", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Explicitly labeled as Sample Reference (never shown as Govt data).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = includeSampleRef, onCheckedChange = { includeSampleRef = it })
                }
            }
        }

        // 3. Current Market Rate & Unit-Converted Lot Valuation
        val latest = forecastResult?.latestRecord ?: matchingRecords.firstOrNull()
        if (latest == null) {
            EmptyStateCard(
                title = "No official mandi records for $selectedCrop",
                subtitle = "Try selecting All Districts/All States or sync official data.gov.in records above."
            )
        } else {
            val isOfficial = !latest.sampleData && latest.scope == "official"
            val minConv = PriceUnitConverter.fromPerQuintal(latest.minPricePerQuintal, displayUnit)
            val modalConv = PriceUnitConverter.fromPerQuintal(latest.modalPricePerQuintal, displayUnit)
            val maxConv = PriceUnitConverter.fromPerQuintal(latest.maxPricePerQuintal, displayUnit)
            val lotQty = lotQtyText.toDoubleOrNull() ?: 0.0
            val lotUnitForCalc = if (displayUnit == "quintal") "quintals" else if (displayUnit == "tonne") "tonnes" else "kg"
            val lotTotal = PriceUnitConverter.computeLotValueInr(lotQty, lotUnitForCalc, latest.modalPricePerQuintal)

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${latest.cropName} (${latest.variety})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${latest.mandi}, ${latest.district}, ${latest.state}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (isOfficial) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isOfficial) "Govt Official" else "Sample Benchmark",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isOfficial) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RatePillBox("Min", PriceUnitConverter.formatInr(minConv, displayUnit), Modifier.weight(1f), highlight = false)
                        RatePillBox("Modal", PriceUnitConverter.formatInr(modalConv, displayUnit), Modifier.weight(1f), highlight = true)
                        RatePillBox("Max", PriceUnitConverter.formatInr(maxConv, displayUnit), Modifier.weight(1f), highlight = false)
                    }

                    if (lotQty > 0.0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Estimated Value ($lotQty $displayUnit @ modal)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "₹${lotTotal.roundToInt()}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Text(
                        text = "Source: ${latest.source} • Date: ${latest.recordedDate}" +
                            (latest.arrivalTonnes?.let { " • Arrivals: ${it.roundToInt()} Tonnes" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Historical Trend & Forecast Chart + AI Intelligence
        if (forecastResult != null) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("AI Price Intelligence & Forecast", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            color = when (forecastResult.confidenceLevel) {
                                "High" -> MaterialTheme.colorScheme.primaryContainer
                                "Medium" -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Confidence: ${forecastResult.confidenceLevel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (forecastResult.historicalSeries.size >= 2) {
                        PriceTrendChart(
                            forecast = forecastResult,
                            displayUnit = displayUnit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(175.dp)
                        )
                    }

                    if (!forecastResult.hasSufficientData) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Insufficient Historical Data for Prediction",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Found ${forecastResult.dataPointsUsed} dated observation(s). FarmLink requires at least ${PriceForecastingEngine.MIN_REQUIRED_POINTS} historical market days before generating a validated future price range — we never invent guesses.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val predMin = PriceUnitConverter.fromPerQuintal(forecastResult.predictedMinPerQuintal, displayUnit)
                        val predModal = PriceUnitConverter.fromPerQuintal(forecastResult.predictedModalPerQuintal, displayUnit)
                        val predMax = PriceUnitConverter.fromPerQuintal(forecastResult.predictedMaxPerQuintal, displayUnit)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Estimated Range on ${forecastResult.targetDate} (${forecastResult.trendDirection})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${PriceUnitConverter.formatInr(predMin, displayUnit)} – ${PriceUnitConverter.formatInr(predMax, displayUnit)}  (Expected Modal: ${PriceUnitConverter.formatInr(predModal, displayUnit)})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Model: ${forecastResult.modelVersion} • Points: ${forecastResult.dataPointsUsed}" +
                                        (forecastResult.validationMapePercent?.let { " • Backtest MAPE: ${String.format(Locale.US, "%.1f", it)}%" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    forecastResult.factors.forEach { factor ->
                        Text(
                            text = "• $factor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Gemini Plain-Language Explanation grounded strictly in statistical output
                    when (forecastExplanationState) {
                        is UiState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Preparing explanation in your language...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UiState.Success -> {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                    Text(forecastExplanationState.data, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        is UiState.Error -> ErrorBanner(forecastExplanationState.message)
                        null -> Unit
                    }
                }
            }
        }

        // 5. Cross-Market Comparison
        if (forecastResult != null && forecastResult.marketComparisons.isNotEmpty()) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Market-Wise Price Comparison", style = MaterialTheme.typography.titleMedium)
                    forecastResult.marketComparisons.take(6).forEach { entry ->
                        val modalC = PriceUnitConverter.fromPerQuintal(entry.latestModalPerQuintal, displayUnit)
                        val minC = PriceUnitConverter.fromPerQuintal(entry.minPerQuintal, displayUnit)
                        val maxC = PriceUnitConverter.fromPerQuintal(entry.maxPerQuintal, displayUnit)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.mandi} (${entry.district})", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${entry.state} • ${entry.recordedDate} • " +
                                            if (entry.isOfficial) "Govt Official" else "Sample Ref",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = PriceUnitConverter.formatInr(modalC, displayUnit),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${PriceUnitConverter.formatInr(minC)}–${PriceUnitConverter.formatInr(maxC)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Optional Price Alerts
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Price Alerts (${priceAlerts.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(onClick = { showAlertForm = !showAlertForm }) {
                        Text(if (showAlertForm) "Close" else "+ Add Alert")
                    }
                }

                if (showAlertForm) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AgriConstants.ALERT_CONDITIONS.forEach { (key, label) ->
                            FilterChip(
                                selected = alertCondition == key,
                                onClick = { alertCondition = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (alertCondition == "ABOVE_TARGET" || alertCondition == "BELOW_TARGET") {
                        OutlinedTextField(
                            value = alertTargetPriceText,
                            onValueChange = { alertTargetPriceText = it },
                            label = { Text("Target Price (₹/$displayUnit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            val target = alertTargetPriceText.toDoubleOrNull() ?: 0.0
                            onCreatePriceAlert(
                                selectedCrop,
                                if (selectedState == "All States") "" else selectedState,
                                if (selectedDistrict == "All Districts") "" else selectedDistrict,
                                target,
                                displayUnit,
                                alertCondition
                            )
                            showAlertForm = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Price Alert")
                    }
                }

                if (priceAlerts.isEmpty()) {
                    Text(
                        text = "Optionally track price increases, decreases, target prices, or new government updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    priceAlerts.forEach { alert ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alert.commodityName, style = MaterialTheme.typography.titleSmall)
                                    val condText = AgriConstants.ALERT_CONDITIONS.firstOrNull { it.first == alert.alertCondition }?.second ?: alert.alertCondition
                                    val targetPart = if (alert.targetPrice > 0.0) " • ₹${alert.targetPrice.roundToInt()}/${alert.priceUnit}" else ""
                                    Text(
                                        text = "$condText$targetPart" + if (alert.district.isNotBlank()) " • ${alert.district}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = alert.notificationEnabled,
                                    onCheckedChange = { enabled -> onTogglePriceAlert(alert.id, enabled) }
                                )
                                IconButton(onClick = { onDeletePriceAlert(alert.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete price alert", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RatePillBox(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean) {
    Surface(
        modifier = modifier,
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun PriceTrendChart(
    forecast: ForecastComputationResult,
    displayUnit: String,
    modifier: Modifier = Modifier,
) {
    val histPoints = forecast.historicalSeries.map { PriceUnitConverter.fromPerQuintal(it.modalPricePerQuintal, displayUnit).toFloat() }
    val forePoints = forecast.forecastSeries.map { PriceUnitConverter.fromPerQuintal(it.predictedModalPerQuintal, displayUnit).toFloat() }
    val foreMin = forecast.forecastSeries.map { PriceUnitConverter.fromPerQuintal(it.predictedMinPerQuintal, displayUnit).toFloat() }
    val foreMax = forecast.forecastSeries.map { PriceUnitConverter.fromPerQuintal(it.predictedMaxPerQuintal, displayUnit).toFloat() }

    val allVals = histPoints + foreMin + foreMax
    if (allVals.isEmpty()) return

    val minV = (allVals.minOrNull() ?: 0f) * 0.94f
    val maxV = ((allVals.maxOrNull() ?: 1f) * 1.06f).coerceAtLeast(minV + 1f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Max ${PriceUnitConverter.formatInr(maxV.toDouble(), displayUnit)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Green = History • Gold = Forecast", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(modifier = modifier) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val totalSteps = (histPoints.size + forePoints.size).coerceAtLeast(2)

                for (i in 0..3) {
                    val y = h * i / 3f
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }

                fun xFor(index: Int): Float = (index.toFloat() / (totalSteps - 1).coerceAtLeast(1)) * (w - 24f) + 12f
                fun yFor(v: Float): Float = h - ((v - minV) / (maxV - minV)) * (h - 24f) - 12f

                // Historical modal line
                if (histPoints.size >= 2) {
                    val histPath = Path()
                    histPoints.forEachIndexed { idx, v ->
                        val p = Offset(xFor(idx), yFor(v))
                        if (idx == 0) histPath.moveTo(p.x, p.y) else histPath.lineTo(p.x, p.y)
                    }
                    drawPath(histPath, color = primaryColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                }
                histPoints.forEachIndexed { idx, v ->
                    drawCircle(primaryColor, radius = 6f, center = Offset(xFor(idx), yFor(v)))
                }

                // Forecast confidence band & trajectory
                if (forePoints.isNotEmpty() && histPoints.isNotEmpty()) {
                    val startIdx = histPoints.size - 1
                    val bandPath = Path()
                    bandPath.moveTo(xFor(startIdx), yFor(histPoints.last()))
                    foreMax.forEachIndexed { i, v ->
                        bandPath.lineTo(xFor(startIdx + 1 + i), yFor(v))
                    }
                    for (i in foreMin.indices.reversed()) {
                        bandPath.lineTo(xFor(startIdx + 1 + i), yFor(foreMin[i]))
                    }
                    bandPath.close()
                    drawPath(bandPath, color = secondaryColor.copy(alpha = 0.2f))

                    val forePath = Path()
                    forePath.moveTo(xFor(startIdx), yFor(histPoints.last()))
                    forePoints.forEachIndexed { i, v ->
                        forePath.lineTo(xFor(startIdx + 1 + i), yFor(v))
                    }
                    drawPath(
                        forePath,
                        color = secondaryColor,
                        style = Stroke(
                            width = 5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = forecast.historicalSeries.firstOrNull()?.date ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Min ${PriceUnitConverter.formatInr(minV.toDouble(), displayUnit)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = forecast.forecastSeries.lastOrNull()?.date ?: forecast.historicalSeries.lastOrNull()?.date ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
