package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.localization.CountryRegistry
import com.example.model.LeaderboardEntry
import com.example.ui.components.RoleBadgePill
import com.example.ui.components.formatCompact
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.NeonCyan

enum class LeaderboardMetric(val label: String, val selector: (LeaderboardEntry) -> Long) {
    HIGH_SCORE("High Score", { it.highScore }),
    LEVEL("Level", { it.level }),
    MONEY("Money", { it.money }),
    DIAMOND("Diamond", { it.diamond }),
    RAINBOW("Rainbow", { it.rainbow }),
    VOID("Void", { it.voidCrystals }),
    AMETHYST("Amethyst", { it.amethyst }),
    CELESTIAL("Celestial", { it.celestial }),
    COMBO("Best Combo", { it.bestCombo }),
    WINS("Match Wins", { it.matchWins })
}

enum class LeaderboardAccountFilter(val label: String) {
    ALL("All Players"),
    CLOUD("Google / Gmail"),
    GUEST("Guests")
}

@Composable
fun LeaderboardScreen(
    strings: AppStrings,
    entries: List<LeaderboardEntry>,
    myCountryCode: String,
    myUserId: String,
    onBack: () -> Unit
) {
    var selectedMetric by remember { mutableStateOf(LeaderboardMetric.HIGH_SCORE) }
    var countryOnly by remember { mutableStateOf(false) }
    var accountFilter by remember { mutableStateOf(LeaderboardAccountFilter.ALL) }

    BackHandler { onBack() }

    val sortedEntries = remember(entries, selectedMetric, countryOnly, accountFilter, myCountryCode) {
        entries
            .filter { entry ->
                val matchesCountry = !countryOnly || entry.countryCode.equals(myCountryCode, ignoreCase = true)
                val matchesAccount = when (accountFilter) {
                    LeaderboardAccountFilter.ALL -> true
                    LeaderboardAccountFilter.CLOUD -> entry.accountType != "guest"
                    LeaderboardAccountFilter.GUEST -> entry.accountType == "guest"
                }
                matchesCountry && matchesAccount
            }
            .sortedWith(
                compareByDescending<LeaderboardEntry> { selectedMetric.selector(it) }
                    .thenByDescending { it.level }
                    .thenBy { it.usernameLower }
            )
    }

    val guestCount = remember(entries) { entries.count { it.accountType == "guest" } }
    val cloudCount = remember(entries) { entries.count { it.accountType != "guest" } }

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
            modifier = Modifier.widthIn(max = 700.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Column {
                    Text(strings.leaderboards, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${entries.size} Real Players ($cloudCount Cloud • $guestCount Guests • 0-Score Included)",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
            }

            // Custom Leaderboard Metric Selector
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = selectedMetric == metric,
                        onClick = { selectedMetric = metric },
                        label = { Text(metric.label) }
                    )
                }
            }

            // Region + Account Filter (All / Google+Gmail / Guests)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !countryOnly,
                    onClick = { countryOnly = false },
                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Global") }
                )
                FilterChip(
                    selected = countryOnly,
                    onClick = { countryOnly = true },
                    label = { Text("${CountryRegistry.countryCodeToFlag(myCountryCode)} $myCountryCode Only") }
                )
                LeaderboardAccountFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = accountFilter == filter,
                        onClick = { accountFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (sortedEntries.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No players in this filter yet. Switch to All Players or play as Guest / Google / Gmail!",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(sortedEntries, key = { idx, item -> "${item.id}_${item.usernameLower}_$idx" }) { index, entry ->
                        val isMe = entry.userId == myUserId
                        val isGuest = entry.accountType == "guest"
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMe) NeonCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (isMe) androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan) else null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (index < 3) MoltenGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = CountryRegistry.countryCodeToFlag(entry.countryCode),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(entry.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            RoleBadgePill(entry.playerRole)
                                            Surface(
                                                color = if (isGuest) MaterialTheme.colorScheme.secondaryContainer else NeonCyan.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isGuest) "GUEST" else "CLOUD",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isGuest) MaterialTheme.colorScheme.onSecondaryContainer else NeonCyan,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Lv.${entry.level} • ${entry.badges.size} Badges • ${entry.countryCode}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = formatCompact(selectedMetric.selector(entry)),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MoltenGold,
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
