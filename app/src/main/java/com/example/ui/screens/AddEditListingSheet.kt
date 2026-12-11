package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.ParsedCropDraft
import com.example.ai.PhotoAssistResult
import com.example.data.model.AgriConstants
import com.example.data.model.AppLanguage
import com.example.data.model.CropListing
import com.example.data.model.CropStatus
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.MarketPriceRecord
import com.example.data.model.UiState
import com.example.market.PriceUnitConverter
import com.example.ui.components.CropCategoryProductPicker
import com.example.ui.components.CropThumbnail
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SelectableLocationFieldWithPicker
import com.example.ui.components.formatQty
import com.example.util.CropImageUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditListingSheet(
    editingListing: CropListing?,
    defaultState: String,
    defaultDistrict: String,
    defaultTown: String,
    preferredLanguage: AppLanguage,
    isBusy: Boolean,
    voiceParseState: UiState<ParsedCropDraft>?,
    photoAssistState: UiState<PhotoAssistResult>?,
    onLookupMarketSuggestion: (cropName: String, district: String, priceUnit: String) -> MarketPriceRecord?,
    onDismiss: () -> Unit,
    onParseVoiceText: (String) -> Unit,
    onAnalyzePhotoUri: (android.graphics.Bitmap) -> Unit,
    onClearAiStates: () -> Unit,
    onSave: (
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
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cropName by remember(editingListing) { mutableStateOf(editingListing?.cropName ?: "") }
    var variety by remember(editingListing) { mutableStateOf(editingListing?.variety ?: "") }
    var category by remember(editingListing) {
        mutableStateOf(
            AgriConstants.groupForCategory(editingListing?.category.orEmpty())?.name
                ?: editingListing?.category?.takeIf { it.isNotBlank() }
                ?: "Grains and Cereals"
        )
    }
    var quantityText by remember(editingListing) { mutableStateOf(editingListing?.let { formatQty(it.quantity) } ?: "") }
    var quantityUnit by remember(editingListing) { mutableStateOf(editingListing?.quantityUnit ?: "quintals") }
    var priceText by remember(editingListing) { mutableStateOf(editingListing?.let { it.pricePerUnit.toInt().toString() } ?: "") }
    var priceUnit by remember(editingListing) { mutableStateOf(editingListing?.priceUnit ?: "quintal") }
    var qualityGrade by remember(editingListing) { mutableStateOf(editingListing?.qualityGrade ?: AgriConstants.QUALITY_GRADES.first()) }
    var harvestDate by remember(editingListing) { mutableStateOf(editingListing?.harvestDate ?: "2026-12-08") }
    var availableFrom by remember(editingListing) { mutableStateOf(editingListing?.availableFrom ?: "2026-12-11") }
    var district by remember(editingListing) { mutableStateOf(editingListing?.district ?: defaultDistrict.ifBlank { "Guntur" }) }
    var town by remember(editingListing) { mutableStateOf(editingListing?.town ?: defaultTown) }
    var description by remember(editingListing) { mutableStateOf(editingListing?.description ?: "") }
    var transportAvailable by remember(editingListing) { mutableStateOf(editingListing?.transportAvailable ?: false) }
    var status by remember(editingListing) { mutableStateOf(editingListing?.status ?: CropStatus.AVAILABLE.label) }
    var imageTokens by remember(editingListing) { mutableStateOf(editingListing?.imageTokens ?: emptyList()) }
    var lastSelectedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    val stateDistricts = remember(defaultState) {
        IndiaGeoAndLanguages.districtsPrioritizedForState(defaultState)
    }
    val townOptions = remember(district, defaultState) {
        IndiaGeoAndLanguages.townsForDistrict(district, defaultState)
    }

    val marketSuggestion = remember(cropName, district, priceUnit) {
        onLookupMarketSuggestion(cropName, district, priceUnit)
    }

    // Voice Input State (uses user's preferred Indian language locale)
    var voiceTranscript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatusMsg by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            speechRecognizer?.destroy()
            onClearAiStates()
        }
    }

    fun beginListening() {
        val sr = speechRecognizer ?: run {
            voiceStatusMsg = "On-device speech recognizer unavailable. Type your crop details below or try the sample phrase."
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                voiceStatusMsg = "Listening in ${preferredLanguage.nativeName} (${preferredLanguage.speechLocale})..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                voiceStatusMsg = "Voice capture ended (code $error). You can type or tap the sample phrase."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val heard = matches?.firstOrNull().orEmpty()
                if (heard.isNotBlank()) {
                    voiceTranscript = heard
                    voiceStatusMsg = "Captured! Extracting fields..."
                    onParseVoiceText(heard)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) voiceTranscript = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, preferredLanguage.speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        sr.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginListening()
        else voiceStatusMsg = "Microphone permission denied. You can still type below."
    }

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val encoded = uris.mapNotNull { CropImageUtils.encodeUriToCompactDataUrl(context, it) }
                if (encoded.isNotEmpty()) {
                    imageTokens = encoded
                }
                lastSelectedBitmap = CropImageUtils.decodeBitmapForAi(context, uris.first())
            }
        }
    }

    // Apply AI parsed voice draft
    LaunchedEffect(voiceParseState) {
        if (voiceParseState is UiState.Success) {
            val d = voiceParseState.data
            cropName = d.cropName
            variety = d.variety
            category = d.category
            quantityText = formatQty(d.quantity)
            quantityUnit = d.quantityUnit
            priceText = d.pricePerUnit.toInt().toString()
            priceUnit = d.priceUnit
            qualityGrade = d.qualityGrade
            district = d.district
            town = d.town
            transportAvailable = d.transportAvailable
            description = d.description
            voiceStatusMsg = "Fields auto-filled from voice! Please review before publishing."
        }
    }

    LaunchedEffect(photoAssistState) {
        if (photoAssistState is UiState.Success) {
            val r = photoAssistState.data
            if (cropName.isBlank()) cropName = r.suggestedCrop
            category = r.suggestedCategory
            qualityGrade = r.suggestedGrade
            if (description.isBlank()) description = r.summary
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingListing == null) "Publish New Crop Listing" else "Edit Crop Listing",
                style = MaterialTheme.typography.headlineSmall
            )

            // Voice Listing Smart Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Voice Listing (${preferredLanguage.nativeName}) + AI", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = "Speak in ${preferredLanguage.englishName} or type below — AI converts your crop speech into listing fields.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = voiceTranscript,
                        onValueChange = { voiceTranscript = it },
                        label = { Text("Voice / text crop description") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("telugu_voice_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (isListening) {
                                    speechRecognizer?.stopListening()
                                    isListening = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) beginListening()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("telugu_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = "Voice microphone",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isListening) "Stop" else "Speak (${preferredLanguage.englishName})")
                        }

                        TextButton(
                            onClick = {
                                voiceTranscript = "నేను గుంటూరు జిల్లా తెనాలి నుండి 45 క్వింటాళ్ల సోనా మసూరి వరి ధాన్యం అమ్ముతున్నాను, క్వింటాల్ ధర 2450 రూపాయలు, గ్రేడ్ A నాణ్యత, రవాణా సౌకర్యం ఉంది."
                            }
                        ) {
                            Text("Try Sample")
                        }

                        Button(
                            onClick = { onParseVoiceText(voiceTranscript) },
                            enabled = voiceTranscript.isNotBlank() && voiceParseState !is UiState.Loading,
                            modifier = Modifier.testTag("telugu_ai_fill_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auto-Fill Fields")
                        }
                    }

                    if (voiceParseState is UiState.Loading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("AI is extracting listing details...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (voiceParseState is UiState.Error) {
                        ErrorBanner(voiceParseState.message)
                    } else if (voiceStatusMsg != null) {
                        Text(voiceStatusMsg!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Photos Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("pick_crop_photos_button")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Crop Photos (${imageTokens.size}/3)")
                }
                if (lastSelectedBitmap != null) {
                    OutlinedButton(
                        onClick = { lastSelectedBitmap?.let(onAnalyzePhotoUri) },
                        enabled = photoAssistState !is UiState.Loading
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Photo Assist")
                    }
                }
            }
            if (photoAssistState is UiState.Loading) {
                Text("Analyzing photo with Gemini Vision...", style = MaterialTheme.typography.bodySmall)
            } else if (photoAssistState is UiState.Error) {
                ErrorBanner(photoAssistState.message)
            }
            if (imageTokens.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(imageTokens) { token ->
                        CropThumbnail(
                            token = token,
                            category = category,
                            contentDescription = "Selected crop photo",
                            modifier = Modifier
                                .size(92.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                    }
                }
            }

            if (formError != null) ErrorBanner(formError!!)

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
                label = { Text("Crop Name * (e.g., Paddy, Spinach, Tomato)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_crop_name_input")
            )
            OutlinedTextField(
                value = variety,
                onValueChange = { variety = it },
                label = { Text("Variety * (e.g., BPT 5204)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Available Qty *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("listing_qty_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Expected Price ₹ *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("listing_price_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Qty Unit", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AgriConstants.QUANTITY_UNITS.forEach { u ->
                            FilterChip(selected = quantityUnit == u, onClick = { quantityUnit = u }, label = { Text(u) })
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Price Per", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AgriConstants.PRICE_UNITS.forEach { u ->
                            FilterChip(selected = priceUnit == u, onClick = { priceUnit = u }, label = { Text(u) })
                        }
                    }
                }
            }

            // Live / Reference Market Price Comparison & Optional Suggestion (never overwrites seller price)
            if (marketSuggestion != null) {
                val minConv = PriceUnitConverter.fromPerQuintal(marketSuggestion.minPricePerQuintal, priceUnit)
                val modalConv = PriceUnitConverter.fromPerQuintal(marketSuggestion.modalPricePerQuintal, priceUnit)
                val maxConv = PriceUnitConverter.fromPerQuintal(marketSuggestion.maxPricePerQuintal, priceUnit)
                val asking = priceText.toDoubleOrNull()
                val comparisonText = when {
                    asking == null || asking <= 0.0 -> "Optional market suggestion: ${PriceUnitConverter.formatInr(modalConv, priceUnit)} (range ${PriceUnitConverter.formatInr(minConv)}–${PriceUnitConverter.formatInr(maxConv)})"
                    asking > maxConv -> "Your asking price is ₹${(asking - modalConv).roundToInt()}/$priceUnit above the mandi modal rate."
                    asking < minConv -> "Your asking price is ₹${(modalConv - asking).roundToInt()}/$priceUnit below the mandi modal rate."
                    else -> "Your asking price is well aligned within the mandi range (${PriceUnitConverter.formatInr(minConv)}–${PriceUnitConverter.formatInr(maxConv)}/$priceUnit)."
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (marketSuggestion.sampleData) "Sample Market Benchmark" else "Official Govt Mandi Benchmark",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "${marketSuggestion.mandi} (${marketSuggestion.district}): Modal ${PriceUnitConverter.formatInr(modalConv, priceUnit)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(text = comparisonText, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Source: ${marketSuggestion.source} • Date: ${marketSuggestion.recordedDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { priceText = modalConv.roundToInt().toString() }
                        ) {
                            Text("Apply Suggested Modal Rate (${PriceUnitConverter.formatInr(modalConv, priceUnit)})")
                        }
                    }
                }
            }

            Text("Quality & Grade", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AgriConstants.QUALITY_GRADES.forEach { g ->
                    FilterChip(selected = qualityGrade == g, onClick = { qualityGrade = g }, label = { Text(g) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = harvestDate,
                    onValueChange = { harvestDate = it },
                    label = { Text("Harvest Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = availableFrom,
                    onValueChange = { availableFrom = it },
                    label = { Text("Available From") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            SelectableLocationFieldWithPicker(
                value = district,
                onValueChange = { district = it },
                label = "District Name *",
                pickerTitle = "Select District",
                options = stateDistricts,
                pickerTestTag = "listing_district_picker_button",
                searchHint = "Search any district...",
                modifier = Modifier.testTag("listing_district_input")
            )

            SelectableLocationFieldWithPicker(
                value = town,
                onValueChange = { town = it },
                label = "Farm / Selling Village or Town *",
                pickerTitle = "Select Village / Town",
                options = townOptions,
                pickerTestTag = "listing_town_picker_button",
                searchHint = "Search village or town...",
                modifier = Modifier.testTag("listing_town_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Crop Description * (moisture, packing, pickup info)") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_description_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transportation available", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = transportAvailable, onCheckedChange = { transportAvailable = it })
            }

            Button(
                onClick = {
                    val qty = quantityText.toDoubleOrNull()
                    val price = priceText.toDoubleOrNull()
                    when {
                        cropName.trim().length < 2 -> formError = "Enter crop name (min 2 chars)."
                        qty == null || qty <= 0.0 -> formError = "Enter valid available quantity."
                        price == null || price <= 0.0 -> formError = "Enter valid expected price."
                        district.trim().length < 2 -> formError = "Enter district name."
                        town.trim().isBlank() -> formError = "Enter town or village."
                        description.trim().length < 4 -> formError = "Add a short crop description (min 4 chars)."
                        else -> {
                            formError = null
                            onSave(
                                cropName,
                                variety.ifBlank { "Standard" },
                                category,
                                qty,
                                quantityUnit,
                                price,
                                priceUnit,
                                qualityGrade,
                                harvestDate,
                                availableFrom,
                                district,
                                town,
                                description,
                                transportAvailable,
                                status,
                                imageTokens
                            )
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("publish_listing_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(if (editingListing == null) "Publish Crop Listing" else "Save Listing Changes")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
