package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.localization.AppStrings
import com.example.model.AchievementCatalog
import com.example.model.CurrencyTier
import com.example.model.LeaderboardEntry
import com.example.model.SkinCatalog
import com.example.ui.components.CurrencyStrip
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.NeonCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopAndExchangeScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    onBuyOrEquipSkin: (String) -> Unit,
    onExchangeCurrency: (CurrencyTier, CurrencyTier, Long) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var fromTier by remember { mutableStateOf(CurrencyTier.MONEY) }
    var toTier by remember { mutableStateOf(CurrencyTier.DIAMOND) }
    var amountInput by remember { mutableStateOf("100") }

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
            modifier = Modifier.widthIn(max = 700.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.shopAndExchange, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }

            CurrencyStrip(profile = profile)

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.skins) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.exchange) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab == 2 }, text = { Text(strings.achievements) })
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        SkinCatalog.allSkins.forEach { skin ->
                            val isUnlocked = profile.unlockedSkins.contains(skin.id)
                            val isEquipped = profile.equippedSkin == skin.id
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = if (isEquipped) androidx.compose.foundation.BorderStroke(1.5.dp, NeonCyan) else null,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(skin.primaryColor.copy(alpha = 0.25f))
                                                .border(2.dp, skin.primaryColor, CircleShape)
                                        )
                                        Column {
                                            Text(skin.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(skin.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (!isUnlocked) {
                                                Text(
                                                    text = "Cost: ${skin.costAmount} ${skin.costTier.displayName}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = skin.costTier.accentColor
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.size(8.dp))
                                    if (isEquipped) {
                                        OutlinedButton(onClick = {}) { Text(strings.equipped) }
                                    } else {
                                        Button(
                                            onClick = { onBuyOrEquipSkin(skin.id) },
                                            modifier = Modifier.testTag("skin_btn_${skin.id}")
                                        ) {
                                            Text(if (isUnlocked) strings.equip else strings.buy)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Currency Exchange", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Rates: 1 Diamond = 10 Money | 1 Rainbow = 100 | 1 Void = 1K | 1 Amethyst = 5K | 1 Celestial = 25K",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text("From:", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CurrencyTier.entries.forEach { tier ->
                                        FilterChip(
                                            selected = fromTier == tier,
                                            onClick = { fromTier = tier },
                                            label = { Text(tier.displayName) }
                                        )
                                    }
                                }

                                Text("To:", style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CurrencyTier.entries.forEach { tier ->
                                        FilterChip(
                                            selected = toTier == tier,
                                            onClick = { toTier = tier },
                                            label = { Text(tier.displayName) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = amountInput,
                                    onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Amount of ${fromTier.displayName} to spend") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("exchange_amount_input")
                                )

                                val spendAmt = amountInput.toLongOrNull() ?: 0L
                                val previewReceive = if (fromTier != toTier) (spendAmt * fromTier.moneyValue) / toTier.moneyValue else 0L
                                Text(
                                    text = "You receive: $previewReceive ${toTier.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MoltenGold
                                )

                                Button(
                                    onClick = { onExchangeCurrency(fromTier, toTier, spendAmt) },
                                    enabled = fromTier != toTier && previewReceive > 0L,
                                    modifier = Modifier.fillMaxWidth().testTag("exchange_convert_button")
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("Convert Now")
                                }
                            }
                        }
                    }

                    2 -> {
                        val stats = profile.toStats()
                        AchievementCatalog.allAchievements.forEach { ach ->
                            val isClaimed = profile.achievements.contains(ach.id)
                            val progress = ach.metricSelector(stats)
                            val ratio = (progress.toFloat() / ach.targetValue.coerceAtLeast(1L)).coerceIn(0f, 1f)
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ach.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "Reward: +${ach.rewardAmount} ${ach.rewardTier.displayName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = EmeraldVictory
                                            )
                                        }
                                        Button(
                                            onClick = { onClaimAchievement(ach.id) },
                                            enabled = !isClaimed && progress >= ach.targetValue
                                        ) {
                                            Text(if (isClaimed) strings.claimed else strings.claimReward)
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier.fillMaxWidth().height(6.dp),
                                        color = NeonCyan
                                    )
                                    Text("${progress.coerceAtMost(ach.targetValue)} / ${ach.targetValue}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
