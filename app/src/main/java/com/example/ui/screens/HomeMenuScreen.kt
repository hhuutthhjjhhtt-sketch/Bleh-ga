package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.localization.CountryRegistry
import com.example.model.ArrowMazeGenerator
import com.example.model.CustomBadge
import com.example.model.DailyRewardCatalog
import com.example.model.DifficultyTier
import com.example.model.GameEvent
import com.example.model.LeaderboardEntry
import com.example.ui.components.ArrowMazeBoardView
import com.example.ui.components.BadgeAvatar
import com.example.ui.components.CurrencyStrip
import com.example.ui.components.EventAnnouncementBanner
import com.example.ui.components.EventAtmosphereBackground
import com.example.ui.components.RoleBadgePill
import com.example.ui.components.formatCompact
import com.example.ui.theme.CoinBadgeNavy
import com.example.ui.theme.CoralTitle
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.SlidePurple
import com.example.viewmodel.AppScreen

@Composable
fun HomeMenuScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    activeEvent: GameEvent,
    eventSecondsRemaining: Int,
    canAccessStaffCommands: Boolean,
    isGoogleSignedIn: Boolean,
    dailyClaimInfo: Pair<Long, Long>,
    customBadges: List<CustomBadge>,
    onNavigate: (AppScreen) -> Unit,
    onOpenOwnerCommands: () -> Unit,
    onOpenStaffEvents: () -> Unit,
    onPlayLevels: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onSignOutOrExit: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val todayDay = System.currentTimeMillis() / 86_400_000L
    val alreadyClaimedToday = dailyClaimInfo.first == todayDay
    val nextDayIdx = (dailyClaimInfo.second % DailyRewardCatalog.sevenDayRewards.size).toInt()
    val nextDaily = DailyRewardCatalog.sevenDayRewards[nextDayIdx]
    val previewBoard = remember { ArrowMazeGenerator.generateSolvableMaze(1L, DifficultyTier.EASY, seed = 42L) }
    val isEventActive = activeEvent != GameEvent.NONE

    Box(modifier = Modifier.fillMaxSize()) {
        EventAtmosphereBackground(activeEvent = activeEvent)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Simple Top Bar: 3-Lines Menu, Player Identity, Coin Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { menuExpanded = true }
                            .testTag("home_hamburger_menu")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.settings) },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onNavigate(AppScreen.SETTINGS)
                            }
                        )
                        if (canAccessStaffCommands) {
                            DropdownMenuItem(
                                text = { Text(strings.ownerCommands, color = MoltenGold, fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MoltenGold) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenOwnerCommands()
                                },
                                modifier = Modifier.testTag("menu_owner_commands")
                            )
                            DropdownMenuItem(
                                text = { Text("Run Events", color = SlidePurple, fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SlidePurple) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenStaffEvents()
                                },
                                modifier = Modifier.testTag("menu_run_events")
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(if (isGoogleSignedIn) strings.signOut else strings.exitGame) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onSignOutOrExit()
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(CountryRegistry.countryCodeToFlag(profile.countryCode), fontSize = 18.sp)
                    Text(
                        profile.username,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isEventActive) Color.White else MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    RoleBadgePill(profile.playerRole)
                }

                Surface(
                    color = CoinBadgeNavy,
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape).background(MoltenGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$", color = Color(0xFF5A3700), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                        Text(formatCompact(profile.money), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            EventAnnouncementBanner(
                activeEvent = activeEvent,
                timeRemainingSec = eventSecondsRemaining
            )

            // Clean Minimal Hero Title + Mini Preview Board
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (isEventActive) Color.White else CoralTitle,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${strings.level.uppercase()} ${profile.level}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEventActive) activeEvent.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clickable { onPlayLevels() }
            ) {
                ArrowMazeBoardView(
                    board = previewBoard,
                    skinId = profile.equippedSkin,
                    slidingArrow = null,
                    blockedArrowId = null,
                    onArrowTapOrSwipe = { onPlayLevels() }
                )
            }

            // Primary Clean Play Buttons
            Button(
                onClick = onPlayLevels,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralTitle, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("play_levels_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("${strings.playLevels} (${strings.level} ${profile.level})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { onNavigate(AppScreen.PLAY_MATCH_SETUP) },
                shape = RoundedCornerShape(18.dp),
                colors = if (isEventActive) {
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.28f),
                        contentColor = Color.White
                    )
                } else {
                    ButtonDefaults.outlinedButtonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("play_match_button")
            ) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = if (isEventActive) activeEvent.accentColor else ElectricBlue)
                Spacer(Modifier.size(8.dp))
                Text(strings.playMatch, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            // Compact Currency Strip
            CurrencyStrip(profile = profile)

            // Simple 2x2 Quick Menu Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SimpleTile(
                    title = strings.leaderboards,
                    icon = Icons.Rounded.Leaderboard,
                    accent = MoltenGold,
                    modifier = Modifier.weight(1f).testTag("leaderboards_button"),
                    onClick = { onNavigate(AppScreen.LEADERBOARDS) }
                )
                SimpleTile(
                    title = strings.shopAndExchange,
                    icon = Icons.Rounded.Storefront,
                    accent = SlidePurple,
                    modifier = Modifier.weight(1f).testTag("shop_exchange_button"),
                    onClick = { onNavigate(AppScreen.SHOP_EXCHANGE) }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SimpleTile(
                    title = strings.settings,
                    icon = Icons.Rounded.Settings,
                    accent = EmeraldVictory,
                    modifier = Modifier.weight(1f).testTag("settings_button"),
                    onClick = { onNavigate(AppScreen.SETTINGS) }
                )
                if (canAccessStaffCommands) {
                    SimpleTile(
                        title = strings.ownerCommands,
                        icon = Icons.Rounded.AdminPanelSettings,
                        accent = MoltenGold,
                        modifier = Modifier.weight(1f).testTag("home_owner_commands_card"),
                        onClick = onOpenOwnerCommands
                    )
                } else {
                    SimpleTile(
                        title = if (alreadyClaimedToday) strings.claimed else strings.dailyRewards,
                        icon = Icons.Rounded.CardGiftcard,
                        accent = CoralTitle,
                        modifier = Modifier.weight(1f).testTag("claim_daily_button"),
                        onClick = onClaimDailyReward
                    )
                }
            }

            // Daily Reward compact bar when Staff tile took the 4th slot
            if (canAccessStaffCommands) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.dailyRewards, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Next: +${nextDaily.amount} ${nextDaily.tier.displayName}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(onClick = onClaimDailyReward, enabled = !alreadyClaimedToday) {
                            Text(if (alreadyClaimedToday) strings.claimed else strings.claimReward)
                        }
                    }
                }
            }

            // Compact Badges Row (if earned)
            if (profile.badges.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MoltenGold)
                    profile.badges.take(5).forEach { badgeName ->
                        val badgeObj = customBadges.firstOrNull { it.name.equals(badgeName, ignoreCase = true) }
                            ?: CustomBadge(name = badgeName, description = badgeName, iconKey = badgeName.lowercase())
                        BadgeAvatar(badge = badgeObj, size = 34.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.size(4.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
