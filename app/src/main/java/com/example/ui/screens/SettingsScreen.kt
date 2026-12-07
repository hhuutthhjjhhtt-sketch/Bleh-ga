package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LocalSettings
import com.example.localization.AppStrings
import com.example.localization.CountryRegistry
import com.example.localization.LanguageRegistry
import com.example.ui.theme.NeonCyan

@Composable
fun SettingsScreen(
    strings: AppStrings,
    settings: LocalSettings,
    onUpdateLanguage: (String) -> Unit,
    onUpdateCountry: (String) -> Unit,
    onUpdateSound: (Boolean) -> Unit,
    onUpdateHaptics: (Boolean) -> Unit,
    onUpdateDarkTheme: (Boolean) -> Unit,
    onUpdateSensitivity: (Float) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showCountryDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val currentLang = remember(settings.languageCode) { LanguageRegistry.findByCode(settings.languageCode) }
    val currentCountry = remember(settings.countryCode) { CountryRegistry.findCountry(settings.countryCode) }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.settings, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }

            // Language Card (Every Language + Arabic RTL)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${currentLang.nativeName} (${currentLang.englishName})", style = MaterialTheme.typography.bodyLarge)
                            if (currentLang.isRtl) {
                                Text("RTL Layout Active", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                            }
                        }
                        OutlinedButton(
                            onClick = { showLanguageDialog = true },
                            modifier = Modifier.testTag("open_language_picker")
                        ) {
                            Text("Change")
                        }
                    }
                }
            }

            // Country / Where Player Lives Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.countryLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${currentCountry.flagEmoji} ${currentCountry.name} (${currentCountry.code})",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val detected = CountryRegistry.detectDeviceCountryCode(context)
                                onUpdateCountry(detected)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.autoDetectCountry)
                        }
                        OutlinedButton(
                            onClick = { showCountryDialog = true },
                            modifier = Modifier.weight(1f).testTag("open_country_picker")
                        ) {
                            Text("Select Country")
                        }
                    }
                }
            }

            // Gameplay & Audio Settings Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingSwitchRow(strings.soundLabel, settings.soundEnabled, onUpdateSound)
                    SettingSwitchRow(strings.hapticsLabel, settings.hapticsEnabled, onUpdateHaptics)
                    SettingSwitchRow(strings.darkThemeLabel, settings.darkTheme, onUpdateDarkTheme)

                    Column {
                        Text(
                            text = "Swipe Sensitivity: ${String.format("%.1fx", settings.swipeSensitivity)}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Slider(
                            value = settings.swipeSensitivity,
                            onValueChange = onUpdateSensitivity,
                            valueRange = 0.5f..2.0f
                        )
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            LanguageRegistry.allLanguages.filter {
                search.isBlank() ||
                    it.nativeName.contains(search, ignoreCase = true) ||
                    it.englishName.contains(search, ignoreCase = true) ||
                    it.code.contains(search, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.languageLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search language...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filtered, key = { it.code }) { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateLanguage(lang.code)
                                        showLanguageDialog = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${lang.nativeName} — ${lang.englishName}")
                                if (lang.code == settings.languageCode) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonCyan)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text(strings.back) }
            }
        )
    }

    if (showCountryDialog) {
        var search by remember { mutableStateOf("") }
        val countries = remember { CountryRegistry.getAllCountries() }
        val filtered = remember(search, countries) {
            countries.filter {
                search.isBlank() ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.code.contains(search, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showCountryDialog = false },
            title = { Text(strings.countryLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search country...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filtered, key = { it.code }) { country ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateCountry(country.code)
                                        showCountryDialog = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${country.flagEmoji} ${country.name} (${country.code})")
                                if (country.code.equals(settings.countryCode, ignoreCase = true)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonCyan)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryDialog = false }) { Text(strings.back) }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
