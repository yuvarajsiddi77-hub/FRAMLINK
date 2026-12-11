package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppStrings
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.UserRole
import com.example.ui.components.AgriBrandBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SelectableLocationFieldWithPicker

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingProfileScreen(
    initialName: String,
    initialRole: UserRole,
    isBusy: Boolean,
    onSaveProfile: (
        displayName: String,
        role: String,
        phone: String,
        state: String,
        district: String,
        town: String,
        preferredLanguage: String,
        farmOrCompanyName: String,
        requestVerification: Boolean
    ) -> Unit,
) {
    var displayName by remember(initialName) { mutableStateOf(initialName) }
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole) }
    var phone by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf("Andhra Pradesh") }
    var stateExpanded by remember { mutableStateOf(false) }
    var district by remember { mutableStateOf(IndiaGeoAndLanguages.districtsForState("Andhra Pradesh").first()) }
    var town by remember { mutableStateOf("") }
    var selectedLangCode by remember { mutableStateOf("en") }
    var langExpanded by remember { mutableStateOf(false) }
    var orgName by remember { mutableStateOf("") }
    var requestVerify by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val activeLanguage = remember(selectedLangCode) { IndiaGeoAndLanguages.findLanguage(selectedLangCode) }
    val strings = remember(selectedLangCode) { AppStrings.forLang(selectedLangCode) }
    val availableDistricts = remember(selectedState) { IndiaGeoAndLanguages.districtsForState(selectedState) }
    val allDistrictOptions = remember(selectedState) { IndiaGeoAndLanguages.districtsPrioritizedForState(selectedState) }
    val townOptions = remember(district, selectedState) { IndiaGeoAndLanguages.townsForDistrict(district, selectedState) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AgriBrandBadge()

            Text(
                text = "Complete Your Marketplace Profile",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Set up your seller or buyer details, Indian location, and preferred language so the app personalizes prices, alerts, and voice search for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (validationError != null) {
                ErrorBanner(message = validationError!!)
            }

            // Preferred Language Dropdown (All 22 Official Indian Languages)
            ExposedDropdownMenuBox(
                expanded = langExpanded,
                onExpandedChange = { langExpanded = !langExpanded }
            ) {
                OutlinedTextField(
                    value = "${activeLanguage.nativeName} (${activeLanguage.englishName})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.languageLabel) },
                    leadingIcon = { Icon(Icons.Filled.Language, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("onboarding_language_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = langExpanded,
                    onDismissRequest = { langExpanded = false }
                ) {
                    IndiaGeoAndLanguages.ALL_LANGUAGES.forEach { lang ->
                        DropdownMenuItem(
                            text = { Text("${lang.nativeName} (${lang.englishName})") },
                            onClick = {
                                selectedLangCode = lang.code
                                langExpanded = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(UserRole.FARMER, UserRole.BUYER).forEach { role ->
                    val isSelected = selectedRole == role
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedRole = role }
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_role_${role.key}"),
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (role == UserRole.FARMER) Icons.Filled.Agriculture else Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = role.label,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Full Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )

            OutlinedTextField(
                value = orgName,
                onValueChange = { orgName = it },
                label = {
                    Text(
                        if (selectedRole == UserRole.FARMER) "Farm / Seller Business Name (optional)"
                        else "Company / Mandi Shop Name (optional)"
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // State Dropdown (All Indian States & UTs)
            ExposedDropdownMenuBox(
                expanded = stateExpanded,
                onExpandedChange = { stateExpanded = !stateExpanded }
            ) {
                OutlinedTextField(
                    value = selectedState,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.stateLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("onboarding_state_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = stateExpanded,
                    onDismissRequest = { stateExpanded = false }
                ) {
                    IndiaGeoAndLanguages.ALL_STATES.forEach { stateName ->
                        DropdownMenuItem(
                            text = { Text(stateName) },
                            onClick = {
                                selectedState = stateName
                                val firstDist = IndiaGeoAndLanguages.districtsForState(stateName).firstOrNull().orEmpty()
                                if (firstDist.isNotBlank()) district = firstDist
                                stateExpanded = false
                            }
                        )
                    }
                }
            }

            Text(
                text = strings.districtLabel,
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableDistricts.forEach { d ->
                    FilterChip(
                        selected = district.equals(d, ignoreCase = true),
                        onClick = { district = d },
                        label = { Text(d) }
                    )
                }
            }
            SelectableLocationFieldWithPicker(
                value = district,
                onValueChange = { district = it },
                label = "District Name *",
                pickerTitle = "Select District",
                options = allDistrictOptions,
                pickerTestTag = "onboarding_district_picker_button",
                searchHint = "Search any district...",
                modifier = Modifier.testTag("onboarding_district_input")
            )

            SelectableLocationFieldWithPicker(
                value = town,
                onValueChange = { town = it },
                label = strings.townLabel,
                pickerTitle = "Select Village / Town",
                options = townOptions,
                pickerTestTag = "onboarding_town_picker_button",
                searchHint = "Search village or town...",
                modifier = Modifier.testTag("onboarding_town_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number (kept private)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_phone_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Your phone number is never shown publicly. It is shared only when you approve a buyer's enquiry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Request Verified Badge",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Admins review profiles to display a Verified Seller/Buyer badge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = requestVerify,
                    onCheckedChange = { requestVerify = it }
                )
            }

            Button(
                onClick = {
                    validationError = null
                    when {
                        displayName.trim().length < 2 -> validationError = "Please enter your full name (min 2 characters)."
                        district.trim().length < 2 -> validationError = "Please enter or select your district."
                        town.trim().isBlank() -> validationError = "Please enter your village or town."
                        else -> onSaveProfile(
                            displayName,
                            selectedRole.key,
                            phone,
                            selectedState,
                            district,
                            town,
                            selectedLangCode,
                            orgName,
                            requestVerify
                        )
                    }
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("onboarding_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(strings.saveProfileButton, style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
