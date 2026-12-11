package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AgriConstants
import com.example.data.model.AppLanguage
import com.example.data.model.CropListing
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.LocalizedUiStrings
import com.example.ui.components.CropListingCard
import com.example.ui.components.DistrictMapExplorer
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SelectableLocationFieldWithPicker
import com.example.ui.state.MarketplaceFilterState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarketplaceScreen(
    listings: List<CropListing>,
    filterState: MarketplaceFilterState,
    savedIds: Set<String>,
    preferredLanguage: AppLanguage,
    userState: String,
    strings: LocalizedUiStrings,
    onUpdateFilter: ((MarketplaceFilterState) -> MarketplaceFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onViewCropDetail: (CropListing) -> Unit,
    onToggleSave: (CropListing, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showMap by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatusMsg by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun startVoiceSearch() {
        val sr = speechRecognizer ?: run {
            voiceStatusMsg = "Speech recognizer unavailable on this device. Please type in ${preferredLanguage.nativeName}."
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                voiceStatusMsg = "${strings.speakToSearchHint} ${preferredLanguage.nativeName}..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                voiceStatusMsg = "Voice search stopped (code $error). Try again or type crop name."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (heard.isNotBlank()) {
                    onUpdateFilter { it.copy(query = heard) }
                    voiceStatusMsg = "${preferredLanguage.nativeName}: \"$heard\""
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    onUpdateFilter { it.copy(query = partial) }
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, preferredLanguage.speechLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, preferredLanguage.speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        sr.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceSearch()
        else voiceStatusMsg = "Microphone permission is required for voice search."
    }

    val districtChoices = remember(userState) {
        listOf("All Districts") + IndiaGeoAndLanguages.districtsPrioritizedForState(userState)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Full-width expanded search bar with integrated Mic icon in user's preferred language
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                        placeholder = { Text(strings.exploreSearchPlaceholder) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (filterState.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onUpdateFilter { it.copy(query = "") } },
                                        modifier = Modifier.testTag("marketplace_clear_search")
                                    ) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (isListening) {
                                            speechRecognizer?.stopListening()
                                            isListening = false
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) startVoiceSearch()
                                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("marketplace_voice_mic_button")
                                ) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                        contentDescription = "Voice search in ${preferredLanguage.englishName}",
                                        tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("marketplace_search_input")
                    )

                    if (voiceStatusMsg != null) {
                        Text(
                            text = voiceStatusMsg!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Category chips + Filter / Map controls cleanly placed below the expanded search bar
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = showFilterSheet || filterState.district != "All Districts" ||
                                filterState.qualityGrade != "All Grades" ||
                                filterState.maxPrice.isNotBlank() ||
                                filterState.minQuantity.isNotBlank() ||
                                filterState.onlyAvailable,
                            onClick = { showFilterSheet = true },
                            leadingIcon = {
                                Icon(Icons.Filled.FilterList, contentDescription = "Filter crops", modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Filters") },
                            modifier = Modifier.testTag("marketplace_filter_button")
                        )
                    }
                    item {
                        FilterChip(
                            selected = showMap,
                            onClick = { showMap = !showMap },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showMap) Icons.Filled.ViewList else Icons.Filled.Map,
                                    contentDescription = if (showMap) "List view" else "Map view",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(if (showMap) "List" else "Map") },
                            modifier = Modifier.testTag("marketplace_map_toggle")
                        )
                    }
                    items(AgriConstants.CATEGORIES) { cat ->
                        FilterChip(
                            selected = filterState.category == cat,
                            onClick = { onUpdateFilter { it.copy(category = cat) } },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("explore_cat_$cat")
                        )
                    }
                }
            }

            if (showMap) {
                item {
                    DistrictMapExplorer(
                        listings = listings,
                        selectedDistrict = filterState.district,
                        onSelectDistrict = { d -> onUpdateFilter { it.copy(district = d) } }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${listings.size} crop listing(s)" +
                            if (filterState.district != "All Districts") " in ${filterState.district}" else "",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (filterState != MarketplaceFilterState()) {
                        TextButton(onClick = onResetFilters) {
                            Text("Reset Filters")
                        }
                    }
                }
            }

            if (listings.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No matching crops found",
                        subtitle = "Try clearing filters or selecting All Districts to explore all available harvests."
                    )
                }
            } else {
                items(listings, key = { it.id }) { listing ->
                    CropListingCard(
                        listing = listing,
                        isSaved = listing.id in savedIds,
                        onToggleSave = { onToggleSave(listing, listing.id in savedIds) },
                        onViewDetails = { onViewCropDetail(listing) },
                        viewDetailsLabel = strings.viewDetailsButton
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Filter Crops", style = MaterialTheme.typography.headlineSmall)

                SelectableLocationFieldWithPicker(
                    value = filterState.district,
                    onValueChange = { dist -> onUpdateFilter { it.copy(district = dist) } },
                    label = "District",
                    pickerTitle = "Select District",
                    options = districtChoices,
                    readOnly = true,
                    pickerTestTag = "marketplace_district_picker_button",
                    searchHint = "Search any district...",
                    modifier = Modifier.testTag("marketplace_district_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    districtChoices.take(8).forEach { dist ->
                        FilterChip(
                            selected = filterState.district == dist,
                            onClick = { onUpdateFilter { it.copy(district = dist) } },
                            label = { Text(dist) }
                        )
                    }
                }

                Text("Quality Grade", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (listOf("All Grades") + AgriConstants.QUALITY_GRADES).forEach { grade ->
                        FilterChip(
                            selected = filterState.qualityGrade == grade,
                            onClick = { onUpdateFilter { it.copy(qualityGrade = grade) } },
                            label = { Text(grade) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = filterState.maxPrice,
                        onValueChange = { v -> onUpdateFilter { it.copy(maxPrice = v) } },
                        label = { Text("Max Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = filterState.minQuantity,
                        onValueChange = { v -> onUpdateFilter { it.copy(minQuantity = v) } },
                        label = { Text("Min Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available listings only", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = filterState.onlyAvailable,
                        onCheckedChange = { checked -> onUpdateFilter { it.copy(onlyAvailable = checked) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear All")
                    }
                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Filters")
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
