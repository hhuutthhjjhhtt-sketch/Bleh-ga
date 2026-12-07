package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopCircle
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.localization.CountryRegistry
import com.example.model.ArrowRarity
import com.example.model.CurrencyTier
import com.example.model.CustomBadge
import com.example.model.GameEvent
import com.example.model.LeaderboardEntry
import com.example.model.PlayerRole
import com.example.ui.components.BadgeAvatar
import com.example.ui.components.EventAnnouncementBanner
import com.example.ui.components.RoleBadgePill
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.NeonCyan
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerCommandsScreen(
    strings: AppStrings,
    currentProfile: LeaderboardEntry,
    allPlayers: List<LeaderboardEntry>,
    customBadges: List<CustomBadge>,
    activeEvent: GameEvent,
    eventSecondsRemaining: Int,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onSetLevel: (LeaderboardEntry, Long) -> Unit,
    onSetMoney: (LeaderboardEntry, Long) -> Unit,
    onSetCurrency: (LeaderboardEntry, CurrencyTier, Long) -> Unit,
    onGrantAllSkins: (LeaderboardEntry) -> Unit,
    onForceNextRarity: (ArrowRarity) -> Unit,
    onTriggerEvent: (GameEvent, Int) -> Unit,
    onGrantRole: (LeaderboardEntry, PlayerRole) -> Unit,
    onCreateBadge: (String, String, String, String?, String) -> Unit,
    onGrantBadgeToPlayer: (LeaderboardEntry, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var targetPlayer by remember(allPlayers, currentProfile) {
        mutableStateOf(allPlayers.firstOrNull { it.id == currentProfile.id } ?: currentProfile)
    }

    var levelInput by remember { mutableStateOf(currentProfile.level.toString()) }
    var moneyInput by remember { mutableStateOf(currentProfile.money.toString()) }
    var selectedTier by remember { mutableStateOf(CurrencyTier.DIAMOND) }
    var tierAmountInput by remember { mutableStateOf("100") }
    var selectedEventDurationSec by remember { mutableIntStateOf(90) }

    // Custom badge creation fields
    var badgeName by remember { mutableStateOf("") }
    var badgeDesc by remember { mutableStateOf("") }
    var badgeIconKey by remember { mutableStateOf("gold") }
    var badgeImageBase64 by remember { mutableStateOf<String?>(null) }
    var badgeAutoTrigger by remember { mutableStateOf("GOLD_ARROW") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            badgeImageBase64 = encodeUriToThumbnailBase64(context, uri)
        }
    }

    val filteredPlayers = remember(allPlayers, searchQuery, currentProfile) {
        val base = if (allPlayers.any { it.id == currentProfile.id }) allPlayers else listOf(currentProfile) + allPlayers
        base.filter {
            searchQuery.isBlank() ||
                it.username.contains(searchQuery, ignoreCase = true) ||
                it.accountType.contains(searchQuery, ignoreCase = true)
        }
    }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MoltenGold)
                Spacer(Modifier.size(8.dp))
                Text(strings.ownerCommands, style = MaterialTheme.typography.headlineMedium, color = MoltenGold, fontWeight = FontWeight.Bold)
            }

            // Active Target Chip
            Text(
                text = "Active Target: ${targetPlayer.username} (${targetPlayer.accountType.uppercase()} • ${targetPlayer.playerRole.displayName})",
                style = MaterialTheme.typography.labelLarge,
                color = NeonCyan
            )

            ScrollableTabRow(selectedTabIndex = selectedTab.coerceIn(0, 3), edgePadding = 4.dp) {
                Tab(selected = selectedTab == 0, onClick = { onSelectTab(0) }, text = { Text("Commands") })
                Tab(selected = selectedTab == 1, onClick = { onSelectTab(1) }, text = { Text("Players & Roles") })
                Tab(selected = selectedTab == 2, onClick = { onSelectTab(2) }, text = { Text("Badges") })
                Tab(
                    selected = selectedTab == 3,
                    onClick = { onSelectTab(3) },
                    text = { Text("Events") },
                    modifier = Modifier.testTag("tab_staff_events")
                )
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // Set Level Command
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Set Level / Money Commands", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = levelInput,
                                        onValueChange = { levelInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text(strings.setLevel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("cmd_set_level_input")
                                    )
                                    Button(
                                        onClick = { onSetLevel(targetPlayer, levelInput.toLongOrNull() ?: 1L) },
                                        modifier = Modifier.testTag("cmd_set_level_btn")
                                    ) { Text("Apply") }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = moneyInput,
                                        onValueChange = { moneyInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text(strings.setMoney) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("cmd_set_money_input")
                                    )
                                    Button(
                                        onClick = { onSetMoney(targetPlayer, moneyInput.toLongOrNull() ?: 0L) },
                                        modifier = Modifier.testTag("cmd_set_money_btn")
                                    ) { Text("Apply") }
                                }
                            }
                        }

                        // Set Any Currency Tier & Skins
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Advanced Economy & Skins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CurrencyTier.entries.forEach { tier ->
                                        FilterChip(
                                            selected = selectedTier == tier,
                                            onClick = { selectedTier = tier },
                                            label = { Text(tier.displayName) }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = tierAmountInput,
                                        onValueChange = { tierAmountInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Set ${selectedTier.displayName}") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = { onSetCurrency(targetPlayer, selectedTier, tierAmountInput.toLongOrNull() ?: 0L) }) {
                                        Text("Set")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onGrantAllSkins(targetPlayer) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Unlock All Skins for ${targetPlayer.username}")
                                }
                            }
                        }

                        // Force Spawn Rare Arrows
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Force Next Arrow Spawn in Levels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ArrowRarity.entries.filter { it != ArrowRarity.STANDARD }.forEach { rarity ->
                                        OutlinedButton(onClick = { onForceNextRarity(rarity) }) {
                                            Text(rarity.displayName, color = rarity.primaryColor)
                                        }
                                    }
                                }
                            }
                        }

                        // Trigger Global Visual & Rarity Events
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Live Events (${if (activeEvent == GameEvent.NONE) "None Active" else activeEvent.title})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedButton(onClick = { onSelectTab(3) }) {
                                        Text("Events Tab")
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GameEvent.entries.forEach { ev ->
                                        FilterChip(
                                            selected = activeEvent == ev,
                                            onClick = { onTriggerEvent(ev, selectedEventDurationSec) },
                                            label = { Text(if (ev == GameEvent.NONE) "End Event" else ev.title) },
                                            modifier = Modifier.testTag("cmd_event_${ev.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val googleCount = filteredPlayers.count { it.accountType == "google" }
                        val guestCount = filteredPlayers.count { it.accountType == "guest" }
                        val staffCount = filteredPlayers.count { it.playerRole.isStaff }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Players: ${filteredPlayers.size}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("Google: $googleCount • Guest: $guestCount", style = MaterialTheme.typography.bodyMedium)
                                    Text("Staff: $staffCount", style = MaterialTheme.typography.labelLarge, color = MoltenGold, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "Role Badges: Admin → \"Yay admin\" • Co-Owner → \"Um ok i guess\" • Owner → \"You are the choosen one\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonCyan
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            label = { Text(strings.searchPlayers) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_player_search")
                        )

                        filteredPlayers.forEach { player ->
                            val isSelected = player.id == targetPlayer.id
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MoltenGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MoltenGold) else null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        targetPlayer = player
                                        levelInput = player.level.toString()
                                        moneyInput = player.money.toString()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(CountryRegistry.countryCodeToFlag(player.countryCode))
                                            Text(player.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            RoleBadgePill(player.playerRole)
                                        }
                                        Text("${player.accountType.uppercase()} • ${player.countryCode} • Lv.${player.level}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        PlayerRole.entries.forEach { role ->
                                            FilterChip(
                                                selected = player.playerRole == role,
                                                onClick = { onGrantRole(player, role) },
                                                label = { Text(role.displayName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Create Badge with Picture, Name, Desc & Auto-Trigger
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.createBadge, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = badgeName,
                                    onValueChange = { badgeName = it },
                                    label = { Text("Badge Name (e.g. Gold)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("badge_name_input")
                                )
                                OutlinedTextField(
                                    value = badgeDesc,
                                    onValueChange = { badgeDesc = it },
                                    label = { Text("Badge Description") },
                                    modifier = Modifier.fillMaxWidth().testTag("badge_desc_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                                        Spacer(Modifier.size(6.dp))
                                        Text(if (badgeImageBase64 != null) "Picture Picked" else "Pick Badge Picture")
                                    }
                                    BadgeAvatar(
                                        badge = CustomBadge(
                                            name = badgeName.ifBlank { "Preview" },
                                            description = badgeDesc,
                                            iconKey = badgeIconKey,
                                            imageData = badgeImageBase64
                                        ),
                                        size = 44.dp
                                    )
                                }

                                Text("Emblem Icon Fallback:", style = MaterialTheme.typography.bodyMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("gold", "diamond", "rainbow", "void", "amethyst", "celestial", "star").forEach { key ->
                                        FilterChip(
                                            selected = badgeIconKey == key,
                                            onClick = { badgeIconKey = key },
                                            label = { Text(key.replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }

                                Text("Auto-Give Badge Rule:", style = MaterialTheme.typography.bodyMedium)
                                val triggers = listOf(
                                    "GOLD_ARROW" to "Saw Gold Arrow",
                                    "DIAMOND_ARROW" to "Saw Diamond Arrow",
                                    "RAINBOW_ARROW" to "Saw Rainbow Arrow",
                                    "VOID_ARROW" to "Saw Void Arrow",
                                    "AMETHYST_ARROW" to "Saw Amethyst Arrow",
                                    "CELESTIAL_ARROW" to "Saw Celestial Arrow",
                                    "LEVEL_10" to "Reach Level 10",
                                    "NONE" to "Manual Only"
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    triggers.forEach { (key, label) ->
                                        FilterChip(
                                            selected = badgeAutoTrigger == key,
                                            onClick = { badgeAutoTrigger = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        onCreateBadge(badgeName, badgeDesc, badgeIconKey, badgeImageBase64, badgeAutoTrigger)
                                        badgeName = ""
                                        badgeDesc = ""
                                    },
                                    enabled = badgeName.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().testTag("save_badge_button")
                                ) {
                                    Text("Save Badge & Rule")
                                }
                            }
                        }

                        // Existing Badges + Give to Self / Target Player
                        Text("Grant Badges to ${targetPlayer.username}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        customBadges.forEach { badge ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        BadgeAvatar(badge = badge, size = 44.dp)
                                        Column {
                                            Text(badge.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(badge.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Auto: ${badge.autoTrigger}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                                        }
                                    }
                                    Button(onClick = { onGrantBadgeToPlayer(targetPlayer, badge.name) }) {
                                        Text("Give")
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // Staff Run Events Tab (Owner, Co-Owner, Admin)
                        EventAnnouncementBanner(
                            activeEvent = activeEvent,
                            timeRemainingSec = eventSecondsRemaining
                        )

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AmethystGlow)
                                    Text(
                                        text = "Staff Event Launcher (${currentProfile.playerRole.displayName})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Run Celestial, Golden Rush, Rainbow Storm, or Void Eclipse for Levels & Multi-Player lobbies.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Event Duration:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(30, 60, 90, 180, 300).forEach { sec ->
                                        FilterChip(
                                            selected = selectedEventDurationSec == sec,
                                            onClick = { selectedEventDurationSec = sec },
                                            label = { Text("${sec}s") },
                                            modifier = Modifier.testTag("event_duration_$sec")
                                        )
                                    }
                                }
                                if (activeEvent != GameEvent.NONE) {
                                    OutlinedButton(
                                        onClick = { onTriggerEvent(GameEvent.NONE, 0) },
                                        modifier = Modifier.fillMaxWidth().testTag("end_active_event_btn")
                                    ) {
                                        Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = DemonCrimson)
                                        Spacer(Modifier.size(6.dp))
                                        Text("End ${activeEvent.title} Now", color = DemonCrimson, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        GameEvent.entries.filter { it != GameEvent.NONE }.forEach { ev ->
                            val isRunning = activeEvent == ev
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isRunning) ev.accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                border = if (isRunning) androidx.compose.foundation.BorderStroke(1.5.dp, ev.accentColor) else null,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ev.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ev.accentColor,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        ev.boostedRarity?.let { boosted ->
                                            Surface(
                                                color = boosted.primaryColor.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(99.dp)
                                            ) {
                                                Text(
                                                    text = "Boosts ${boosted.displayName} Arrows",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = boosted.primaryColor,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = ev.bannerText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { onTriggerEvent(ev, selectedEventDurationSec) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ev.accentColor,
                                            contentColor = Color(0xFF0E1324)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("run_event_${ev.name.lowercase()}")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = if (isRunning) "Restart ${ev.title} (${selectedEventDurationSec}s)" else "Run ${ev.title} (${selectedEventDurationSec}s)",
                                            fontWeight = FontWeight.Bold
                                        )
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

private fun encodeUriToThumbnailBase64(context: android.content.Context, uri: Uri): String? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(stream) ?: return null
        stream.close()
        val scaled = Bitmap.createScaledBitmap(original, 128, 128, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}
