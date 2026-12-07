package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.model.GameEvent
import com.example.model.LeaderboardEntry
import com.example.model.MazeArrow
import com.example.ui.components.ArrowMazeBoardView
import com.example.ui.components.EventAnnouncementBanner
import com.example.ui.components.EventAtmosphereBackground
import com.example.ui.components.LevelCompletedConfettiOverlay
import com.example.ui.components.RoleBadgePill
import com.example.ui.components.formatCompact
import com.example.ui.theme.CoinBadgeNavy
import com.example.ui.theme.CoralTitle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftCloud
import com.example.viewmodel.LevelsGameState

@Composable
fun GamePlayScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    state: LevelsGameState,
    activeEvent: GameEvent,
    eventSecondsRemaining: Int,
    canAccessStaffCommands: Boolean,
    onArrowTap: (MazeArrow) -> Unit,
    onHint: () -> Unit,
    onMagnet: () -> Unit,
    onRestartLevel: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenOwnerCommands: () -> Unit,
    onOpenStaffEvents: () -> Unit,
    onPlayAgain: () -> Unit,
    onExitGame: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isEventActive = activeEvent != GameEvent.NONE

    BackHandler { onExitGame() }

    Box(modifier = Modifier.fillMaxSize()) {
        EventAtmosphereBackground(activeEvent = activeEvent)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            // Top Row: 3-Lines Menu Button (left) & Gold Coin Pill (right) — matches screenshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Surface(
                        color = SoftCloud,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (!state.isPaused && !state.isGameOver) onTogglePause()
                                menuExpanded = true
                            }
                            .testTag("ingame_hamburger_menu")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Menu",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.resume) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                if (state.isPaused) onTogglePause()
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
                                modifier = Modifier.testTag("ingame_owner_commands")
                            )
                            DropdownMenuItem(
                                text = { Text("Run Events", color = Color(0xFFD8B4FE), fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFD8B4FE)) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenStaffEvents()
                                },
                                modifier = Modifier.testTag("ingame_run_events")
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(strings.exitGame, color = DemonCrimson) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = DemonCrimson) },
                            onClick = {
                                menuExpanded = false
                                onExitGame()
                            },
                            modifier = Modifier.testTag("ingame_exit_game")
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoleBadgePill(profile.playerRole)
                    // Coin Pill (matches top-right of screenshot)
                    Surface(
                        color = CoinBadgeNavy,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MoltenGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$", color = Color(0xFF5A3700), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                            Text(
                                text = formatCompact(profile.money),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            EventAnnouncementBanner(
                activeEvent = activeEvent,
                timeRemainingSec = eventSecondsRemaining
            )

            // Center Title, Level & 3 Hearts (matches screenshot)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isEventActive) Color.White else CoralTitle,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${strings.level.uppercase()} ${state.currentLevel} • ${state.difficulty.displayName.uppercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEventActive) activeEvent.accentColor else state.difficulty.accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Heart",
                            tint = if (idx < state.lives) DemonCrimson else Color(0xFFBDC3CE),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                val timeFormatted = if (state.levelTimeRemainingSec >= 60) {
                    val m = state.levelTimeRemainingSec / 60
                    val s = state.levelTimeRemainingSec % 60
                    "%d:%02d".format(m, s)
                } else {
                    "${state.levelTimeRemainingSec}s"
                }
                Text(
                    text = "${state.speedLabel} • $timeFormatted • ${state.board.arrows.size} arrows",
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        state.levelTimeRemainingSec <= 10 -> DemonCrimson
                        isEventActive -> Color(0xFFE9D5FF)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (state.levelTimeRemainingSec <= 10 || isEventActive) FontWeight.Bold else FontWeight.Normal
                )
                state.lastFeedback?.let { fb ->
                    Surface(
                        color = if (isEventActive) Color.Black.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = fb,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isEventActive) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Arrow Maze Board
            ArrowMazeBoardView(
                board = state.board,
                skinId = profile.equippedSkin,
                slidingArrow = state.slidingArrow,
                blockedArrowId = state.blockedArrowId,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                onArrowTapOrSwipe = onArrowTap
            )

            // Bottom 3 Power-up Buttons (Hint $50, Clear 1 $100, Reset FREE without resetting timer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PowerUpSquareButton(
                    icon = Icons.Rounded.Lightbulb,
                    iconTint = MoltenGold,
                    label = "Hint",
                    costLabel = "$50",
                    canAfford = profile.money >= 50L,
                    onClick = onHint,
                    modifier = Modifier.testTag("powerup_hint")
                )
                PowerUpSquareButton(
                    icon = Icons.Rounded.AutoFixHigh,
                    iconTint = CoralTitle,
                    label = "Clear 1",
                    costLabel = "$100",
                    canAfford = profile.money >= 100L,
                    onClick = onMagnet,
                    modifier = Modifier.testTag("powerup_magnet")
                )
                PowerUpSquareButton(
                    icon = Icons.Rounded.Refresh,
                    iconTint = Color(0xFFF59E0B),
                    label = "Reset",
                    costLabel = "FREE",
                    canAfford = true,
                    onClick = onRestartLevel,
                    modifier = Modifier.testTag("powerup_reset")
                )
            }
        }

        // Pause Modal
        if (state.isPaused && !state.isGameOver) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(0.84f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = CoralTitle)
                        Button(onClick = onTogglePause, modifier = Modifier.fillMaxWidth()) { Text(strings.resume) }
                        if (canAccessStaffCommands) {
                            OutlinedButton(onClick = onOpenOwnerCommands, modifier = Modifier.fillMaxWidth()) {
                                Text(strings.ownerCommands, color = MoltenGold)
                            }
                        }
                        OutlinedButton(onClick = onExitGame, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.exitGame, color = DemonCrimson)
                        }
                    }
                }
            }
        }

        // Game Over Modal
        if (state.isGameOver) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.gameOver, style = MaterialTheme.typography.headlineMedium, color = CoralTitle)
                        Text("${strings.level} ${state.currentLevel} • ${strings.score}: ${state.score}", style = MaterialTheme.typography.titleMedium)
                        Text("+${state.earnedMoney} Money earned", style = MaterialTheme.typography.bodyMedium, color = MoltenGold)
                        Button(onClick = onPlayAgain, modifier = Modifier.fillMaxWidth().testTag("play_again_button")) {
                            Text(strings.playAgain)
                        }
                        OutlinedButton(onClick = onExitGame, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.exitGame)
                        }
                    }
                }
            }
        }

        // Level Completed Confetti & +Bonus Seconds Popup
        LevelCompletedConfettiOverlay(
            completedLevel = state.completedLevelPopup?.completedLevel,
            bonusSeconds = state.completedLevelPopup?.bonusSeconds ?: 0,
            visible = state.completedLevelPopup != null,
            nextLevel = state.completedLevelPopup?.nextLevel
        )
        }
    }
}

@Composable
private fun PowerUpSquareButton(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    costLabel: String,
    canAfford: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = if (canAfford) Color(0xFF8FA3BA) else Color(0xFFB5C0CE),
            shape = RoundedCornerShape(16.dp),
            modifier = modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, SoftBorder, RoundedCornerShape(16.dp))
                .clickable { onClick() }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(28.dp))
                Text(label, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Surface(
            color = if (costLabel == "FREE") Color(0xFF10B981) else if (canAfford) CoinBadgeNavy else DemonCrimson,
            shape = RoundedCornerShape(99.dp)
        ) {
            Text(
                text = costLabel,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
