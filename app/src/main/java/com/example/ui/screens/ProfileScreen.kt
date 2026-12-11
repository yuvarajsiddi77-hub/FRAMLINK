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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.NotificationItem
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SelectableLocationFieldWithPicker
import com.example.ui.components.VerifiedBadge

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userAccount: UserAccount?,
    userEmail: String?,
    notifications: List<NotificationItem>,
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
    onSwitchRole: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    var displayName by remember(userAccount) { mutableStateOf(userAccount?.displayName ?: "") }
    var phone by remember(userAccount) { mutableStateOf(userAccount?.phone ?: "") }
    var selectedState by remember(userAccount) {
        mutableStateOf(userAccount?.state?.ifBlank { "Andhra Pradesh" } ?: "Andhra Pradesh")
    }
    var stateExpanded by remember { mutableStateOf(false) }
    var district by remember(userAccount) { mutableStateOf(userAccount?.district?.ifBlank { "Guntur" } ?: "Guntur") }
    var town by remember(userAccount) { mutableStateOf(userAccount?.town ?: "") }
    var selectedLangCode by remember(userAccount) {
        mutableStateOf(userAccount?.preferredLanguage?.ifBlank { "en" } ?: "en")
    }
    var langExpanded by remember { mutableStateOf(false) }
    var orgName by remember(userAccount) { mutableStateOf(userAccount?.farmOrCompanyName ?: "") }
    var reqVerify by remember(userAccount) { mutableStateOf(userAccount?.verificationRequested ?: false) }

    val activeLanguage = remember(selectedLangCode) { IndiaGeoAndLanguages.findLanguage(selectedLangCode) }
    val strings = remember(selectedLangCode) { AppStrings.forLang(selectedLangCode) }
    val availableDistricts = remember(selectedState) { IndiaGeoAndLanguages.districtsForState(selectedState) }
    val allDistrictOptions = remember(selectedState) { IndiaGeoAndLanguages.districtsPrioritizedForState(selectedState) }
    val townOptions = remember(district, selectedState) { IndiaGeoAndLanguages.townsForDistrict(district, selectedState) }

    val currentRole = UserRole.fromKey(userAccount?.role)
    val nextRole = if (currentRole == UserRole.FARMER) UserRole.BUYER else UserRole.FARMER

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                Column {
                                    Text(userAccount?.displayName ?: "FarmLink User", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "${currentRole.label} • ${activeLanguage.nativeName} • ${userEmail ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (userAccount?.verified == true) VerifiedBadge()
                        }

                        OutlinedButton(
                            onClick = { onSwitchRole(nextRole.key) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("switch_role_button")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Switch Active Mode to ${nextRole.label}")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Edit Profile & Preferences", style = MaterialTheme.typography.titleMedium)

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
                                    .testTag("profile_language_dropdown")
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

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = orgName,
                            onValueChange = { orgName = it },
                            label = { Text("Seller / Business Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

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
                                    .testTag("profile_state_dropdown")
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

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            label = strings.districtLabel,
                            pickerTitle = "Select District",
                            options = allDistrictOptions,
                            pickerTestTag = "profile_district_picker_button",
                            searchHint = "Search any district...",
                            modifier = Modifier.testTag("profile_district_input")
                        )
                        SelectableLocationFieldWithPicker(
                            value = town,
                            onValueChange = { town = it },
                            label = strings.townLabel,
                            pickerTitle = "Select Village / Town",
                            options = townOptions,
                            pickerTestTag = "profile_town_picker_button",
                            searchHint = "Search village or town...",
                            modifier = Modifier.testTag("profile_town_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number (shared only on approved enquiries)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (userAccount?.verified == false) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Request Admin Verification", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = reqVerify, onCheckedChange = { reqVerify = it })
                            }
                        }
                        Button(
                            onClick = {
                                onSaveProfile(
                                    displayName,
                                    currentRole.key,
                                    phone,
                                    selectedState,
                                    district,
                                    town,
                                    selectedLangCode,
                                    orgName,
                                    reqVerify
                                )
                            },
                            enabled = !isBusy && displayName.trim().length >= 2 && district.trim().length >= 2 && town.trim().isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_button")
                        ) {
                            Text("Save Profile Changes")
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Notifications & Alerts (${notifications.size})", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard("All caught up", "Enquiry updates, crop matches, and market price alerts appear here.")
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    Card(
                        modifier = Modifier.clickable { onMarkNotificationRead(notif.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.read) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
