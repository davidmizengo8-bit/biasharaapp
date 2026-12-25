package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.firebase.AppThemeMode
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.SokoStrings
import com.example.data.model.TanzaniaLocations
import com.example.data.model.UserProfile
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileScreen(
    authDisplayName: String?,
    authEmail: String?,
    profileState: UiState<UserProfile?>,
    language: AppLanguage,
    themeMode: AppThemeMode,
    strings: SokoStrings,
    isBusy: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSaveProfile: (displayName: String, phone: String?, region: String, district: String, accountType: String) -> Unit,
    onSignOut: () -> Unit
) {
    val loaded = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf(authDisplayName ?: "") }
    var phone by remember { mutableStateOf("") }
    var region by remember { mutableStateOf(TanzaniaLocations.defaultRegion()) }
    var district by remember { mutableStateOf(TanzaniaLocations.defaultDistrict(region)) }
    var accountType by remember { mutableStateOf("customer") }
    var showLocationPicker by remember { mutableStateOf(false) }

    LaunchedEffect(loaded?.id, loaded?.displayName, loaded?.phone, loaded?.region, loaded?.district, loaded?.accountType) {
        if (loaded != null) {
            displayName = loaded.displayName
            phone = loaded.phone ?: ""
            region = loaded.region
            district = loaded.district
            accountType = loaded.accountType
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }

        // User Identity Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Navy900,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { authDisplayName ?: "SokoLink User" },
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    authEmail?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        // Bilingual Language Switcher
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.languageSectionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = language == AppLanguage.SW,
                        onClick = { onSelectLanguage(AppLanguage.SW) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("profile_lang_sw")
                    ) { Text("Kiswahili") }
                    SegmentedButton(
                        selected = language == AppLanguage.EN,
                        onClick = { onSelectLanguage(AppLanguage.EN) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("profile_lang_en")
                    ) { Text("English") }
                }
            }
        }

        // Theme Mode Switcher
        ThemeModeSelectorCard(
            themeMode = themeMode,
            strings = strings,
            onSelectThemeMode = onSelectThemeMode,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Profile Form
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.accountDetailsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(strings.displayNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showLocationPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("$district, $region")
                }
                Text(strings.accountTypeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = accountType == "customer",
                        onClick = { accountType = "customer" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(strings.accountCustomer) }
                    SegmentedButton(
                        selected = accountType == "business",
                        onClick = { accountType = "business" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.accountBusiness) }
                }
                Button(
                    onClick = {
                        onSaveProfile(displayName, phone.ifBlank { null }, region, district, accountType)
                    },
                    enabled = !isBusy && displayName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button")
                ) {
                    Text(strings.saveProfile)
                }
            }
        }

        // Sign Out
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(50.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.signOut, color = MaterialTheme.colorScheme.error)
        }
    }

    if (showLocationPicker) {
        RegionDistrictPickerSheet(
            strings = strings,
            allowAllTanzania = false,
            initialRegion = region,
            initialDistrict = district,
            onDismiss = { showLocationPicker = false },
            onSelected = { reg, dist ->
                if (reg != null) region = reg
                if (dist != null) district = dist
            }
        )
    }
}
