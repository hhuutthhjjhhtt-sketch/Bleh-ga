package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.model.ArrowMazeBoard
import com.example.model.ArrowMazeGenerator
import com.example.model.CustomBadge
import com.example.model.DifficultyTier
import com.example.model.GameEvent
import com.example.model.LeaderboardEntry
import com.example.model.MatchParticipant
import com.example.model.MatchRoom
import com.example.model.MazeArrow
import com.example.model.PlayerRole
import com.example.ui.components.ArrowMazeBoardView
import com.example.ui.components.BadgeAvatar
import com.example.ui.components.EventAnnouncementBanner
import com.example.ui.components.EventAtmosphereBackground
import com.example.ui.components.LevelCompletedConfettiOverlay
import com.example.ui.components.RoleBadgePill
import com.example.ui.theme.CoralTitle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.MoltenGold
import com.example.viewmodel.LocalDuelState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchSetupScreen(
    strings: AppStrings,
    myUserId: String,
    selectedDifficulty: DifficultyTier,
    selectedLevel: Long,
    selectedScreenCount: Int,
    openRooms: List<MatchRoom>,
    allPlayers: List<LeaderboardEntry>,
    customBadges: List<CustomBadge>,
    isGoogleSignedIn: Boolean,
    canAccessMultiplayer: Boolean,
    isOwnerPrivileged: Boolean,
    onSelectDifficulty: (DifficultyTier) -> Unit,
    onSelectLevel: (Long) -> Unit,
    onSelectScreenCount: (Int) -> Unit,
    onRandomize: () -> Unit,
    onStartLocalDuel: (List<String>) -> Unit,
    onCreateOnlineRoom: () -> Unit,
    onJoinOnlineRoom: (MatchRoom) -> Unit,
    onRequireSignUp: () -> Unit,
    onBack: () -> Unit
) {
    val playerNames = remember { mutableStateListOf("Player 2", "Player 3", "Player 4", "Player 5", "Player 6") }
    var levelText by remember(selectedLevel) { mutableStateOf(selectedLevel.toString()) }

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
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(
                    strings.playMatch,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Custom Screens (2-6), Difficulty, and Levels (1-9999)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = ElectricBlue)
                        Text(
                            "Custom Screens (2–6 Max)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (2..6).forEach { count ->
                            FilterChip(
                                selected = selectedScreenCount == count,
                                onClick = { onSelectScreenCount(count) },
                                label = { Text("$count Screens") },
                                modifier = Modifier.testTag("screen_count_chip_$count")
                            )
                        }
                    }

                    Text(
                        strings.chooseDifficulty,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DifficultyTier.entries.forEach { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff,
                                onClick = { onSelectDifficulty(diff) },
                                label = {
                                    Text(if (diff.isExtremeReward) "${diff.displayName} (2x)" else diff.displayName)
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${strings.level}: $selectedLevel (1–9999)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Slider(
                                value = selectedLevel.toFloat(),
                                onValueChange = {
                                    val clamped = it.toLong().coerceIn(1L, 9999L)
                                    onSelectLevel(clamped)
                                },
                                valueRange = 1f..9999f
                            )
                        }
                        OutlinedTextField(
                            value = levelText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(4)
                                levelText = digits
                                digits.toLongOrNull()?.let { parsed ->
                                    onSelectLevel(parsed.coerceIn(1L, 9999L))
                                }
                            },
                            label = { Text("1-9999") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .widthIn(min = 92.dp, max = 110.dp)
                                .testTag("match_level_input")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1L, 50L, 250L, 1000L, 5000L, 9999L).forEach { preset ->
                            FilterChip(
                                selected = selectedLevel == preset,
                                onClick = { onSelectLevel(preset) },
                                label = { Text("Lv.$preset") }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRandomize,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("random_difficulty_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, tint = MoltenGold)
                        Spacer(Modifier.size(8.dp))
                        Text(strings.randomDifficultyLevel)
                    }
                }
            }

            // Primary Online Multi-Screen Live Match (2 to 6 Real Players Only)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldVictory)
                        Text(
                            "${strings.onlineMatchLobby} • $selectedScreenCount Screens",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = when {
                            isGoogleSignedIn -> "Wait for real players to click Join (2–6 screens), or join an open room below. Other players' screens are locked and show their live moves!"
                            isOwnerPrivileged -> "Owner Multi-Player Access Unlocked! Start a multi-screen room right away, or sign in with Google/Gmail to play with remote players."
                            else -> "Online Multi-Player (2–6 screens) requires a Google or Gmail account! Sign in to host or join live rooms."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (canAccessMultiplayer) MaterialTheme.colorScheme.onSurfaceVariant else DemonCrimson,
                        fontWeight = if (canAccessMultiplayer) FontWeight.Normal else FontWeight.Bold
                    )
                    Button(
                        onClick = { if (canAccessMultiplayer) onCreateOnlineRoom() else onRequireSignUp() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_online_room_button")
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = if (canAccessMultiplayer) {
                                "${strings.createMatch} ($selectedScreenCount Screens • ${selectedDifficulty.displayName} Lv.$selectedLevel)"
                            } else {
                                "Sign In (Google / Gmail) to Play Online"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (openRooms.isNotEmpty()) {
                        openRooms.forEach { room ->
                            val alreadyIn = room.hostUid == myUserId || room.memberUids.contains(myUserId)
                            val maxP = room.maxPlayers.coerceIn(2L, 6L)
                            val isFull = room.memberUids.size >= maxP
                            val hostEntry = allPlayers.firstOrNull { it.userId == room.hostUid }
                            val hostLevel = maxOf(room.hostLevel, hostEntry?.level ?: 1L)
                            val hostRole = PlayerRole.fromRaw(hostEntry?.role ?: room.hostRole)
                            val hostBadges = (if (room.hostBadges.isNotEmpty()) room.hostBadges else hostEntry?.badges.orEmpty()).distinct()
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    room.hostName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                RoleBadgePill(hostRole)
                                            }
                                            Text(
                                                text = "${room.memberUids.size}/$maxP Screens • Lv.$hostLevel • ${room.difficulty} Lv.${room.startLevel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (alreadyIn) {
                                            OutlinedButton(
                                                onClick = { onJoinOnlineRoom(room) },
                                                modifier = Modifier.testTag("open_own_room_button")
                                            ) {
                                                Text("Open Room")
                                            }
                                        } else {
                                            Button(
                                                onClick = { onJoinOnlineRoom(room) },
                                                enabled = !isFull,
                                                modifier = Modifier.testTag("join_room_button_${room.id}")
                                            ) {
                                                Text(if (isFull) "Full" else strings.joinMatch)
                                            }
                                        }
                                    }
                                    if (hostBadges.isNotEmpty()) {
                                        LobbyBadgesRow(badges = hostBadges, customBadges = customBadges)
                                    }
                                }
                            }
                        }
                    } else if (isGoogleSignedIn) {
                        Text(
                            text = "No open rooms yet — tap Create Room to wait for 2–6 real players!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Secondary Offline Multi-Screen Practice (2 to 6 screens on Same Device)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.People, contentDescription = null, tint = CoralTitle)
                        Text(
                            "Same-Device $selectedScreenCount-Screen Practice (Offline)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    for (idx in 0 until (selectedScreenCount - 1)) {
                        OutlinedTextField(
                            value = playerNames[idx],
                            onValueChange = { playerNames[idx] = it },
                            label = { Text("Player ${idx + 2} Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedButton(
                        onClick = { onStartLocalDuel(playerNames.take(selectedScreenCount - 1)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_local_duel_button")
                    ) {
                        Text(
                            "Start $selectedScreenCount-Screen Practice (${selectedDifficulty.displayName} Lv.$selectedLevel)",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LocalMultiScreenDuelScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    duelState: LocalDuelState,
    activeEvent: GameEvent,
    eventSecondsRemaining: Int,
    canAccessStaffCommands: Boolean,
    onArrowTapPlayer: (Int, MazeArrow) -> Unit,
    onTogglePause: () -> Unit,
    onOpenOwnerCommands: () -> Unit,
    onRematch: () -> Unit,
    onExitMatch: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isEventActive = activeEvent != GameEvent.NONE

    BackHandler { onExitMatch() }

    Box(modifier = Modifier.fillMaxSize()) {
        EventAtmosphereBackground(activeEvent = activeEvent)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(8.dp)
        ) {
            val isWide = maxWidth > maxHeight
            val players = duelState.players
            val accentColors = listOf(ElectricBlue, MoltenGold, EmeraldVictory, CoralTitle, Color(0xFF9C27B0), Color(0xFF00BCD4))

            val dividerBar: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EventAnnouncementBanner(activeEvent = activeEvent, timeRemainingSec = eventSecondsRemaining)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${players.size} Screens • ${duelState.difficulty.displayName} Lv.${duelState.startLevel} • ${duelState.timeRemainingSec}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isEventActive) Color.White else CoralTitle,
                            fontWeight = FontWeight.Bold
                        )
                        Box {
                            IconButton(onClick = {
                                if (!duelState.isPaused && !duelState.isFinished) onTogglePause()
                                menuExpanded = true
                            }) {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = "Menu",
                                    tint = if (isEventActive) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(strings.resume) },
                                    onClick = {
                                        menuExpanded = false
                                        if (duelState.isPaused) onTogglePause()
                                    }
                                )
                                if (canAccessStaffCommands) {
                                    DropdownMenuItem(
                                        text = { Text(strings.ownerCommands, color = MoltenGold) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenOwnerCommands()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(strings.exitGame, color = DemonCrimson) },
                                    onClick = {
                                        menuExpanded = false
                                        onExitMatch()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val playerPanel: @Composable (Int, Modifier, Boolean) -> Unit = { idx, mod, rotate180 ->
                val p = players[idx]
                val accent = accentColors[idx % accentColors.size]
                Surface(
                    color = if (isEventActive) Color.Black.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = mod
                        .rotate(if (rotate180) 180f else 0f)
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${p.name}: ${p.score}",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${p.combo}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEventActive) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ArrowMazeBoardView(
                                board = p.board,
                                skinId = profile.equippedSkin,
                                slidingArrow = p.slidingArrow,
                                blockedArrowId = p.blockedArrowId,
                                interactive = !p.clearedCurrentLevel,
                                modifier = Modifier.fillMaxSize(),
                                onArrowTapOrSwipe = { arrow -> onArrowTapPlayer(idx, arrow) }
                            )
                            if (p.clearedCurrentLevel && duelState.completedLevelPopup == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "CLEARED!\nWaiting for other screens...",
                                        color = EmeraldVictory,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (players.size == 2) {
                if (isWide) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        dividerBar()
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            playerPanel(0, Modifier.weight(1f).fillMaxHeight(), false)
                            playerPanel(1, Modifier.weight(1f).fillMaxHeight(), false)
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        playerPanel(1, Modifier.weight(1f).fillMaxWidth(), true)
                        dividerBar()
                        playerPanel(0, Modifier.weight(1f).fillMaxWidth(), false)
                    }
                }
            } else {
                val cols = if (isWide) 3 else 2
                val rows = (players.size + cols - 1) / cols
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dividerBar()
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until cols) {
                                val idx = r * cols + c
                                if (idx < players.size) {
                                    playerPanel(idx, Modifier.weight(1f).fillMaxHeight(), false)
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            if (duelState.isFinished) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(duelState.winnerText ?: "Match Over", style = MaterialTheme.typography.headlineMedium, color = CoralTitle)
                            players.sortedByDescending { it.score }.forEachIndexed { rank, p ->
                                Text("#${rank + 1} ${p.name}: ${p.score}", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(onClick = onRematch, modifier = Modifier.fillMaxWidth()) { Text(strings.playAgain) }
                            OutlinedButton(onClick = onExitMatch, modifier = Modifier.fillMaxWidth()) { Text(strings.exitGame) }
                        }
                    }
                }
            }
        }

        LevelCompletedConfettiOverlay(
            completedLevel = duelState.completedLevelPopup?.completedLevel,
            bonusSeconds = duelState.completedLevelPopup?.bonusSeconds ?: 0,
            visible = duelState.completedLevelPopup != null,
            nextLevel = duelState.completedLevelPopup?.nextLevel
        )
    }
}

@Composable
fun OnlineMatchArenaScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    room: MatchRoom?,
    participants: List<MatchParticipant>,
    allPlayers: List<LeaderboardEntry>,
    customBadges: List<CustomBadge>,
    activeEvent: GameEvent,
    eventSecondsRemaining: Int,
    isOwnerPrivileged: Boolean = false,
    onSubmitMove: (MazeArrow, Long, List<Long>, Boolean) -> Unit,
    onBlockedTap: () -> Unit,
    onStartEarly: () -> Unit,
    onTimerExpired: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    BackHandler { onBack() }

    if (room == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = CoralTitle)
                Text("Connecting to live match room...", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    val roomEvent = GameEvent.fromRaw(room.activeEvent)
    val effectiveEvent = if (activeEvent != GameEvent.NONE) activeEvent else roomEvent
    val isEventActive = effectiveEvent != GameEvent.NONE

    val maxScreens = room.maxPlayers.toInt().coerceIn(2, 6)
    val currentRoomLevel = room.currentLevel.coerceAtLeast(room.startLevel)
    val diffTier = DifficultyTier.fromRaw(room.difficulty)
    val baseBoard = remember(room.id, room.seed, currentRoomLevel, room.difficulty, effectiveEvent) {
        ArrowMazeGenerator.generateSolvableMaze(
            level = currentRoomLevel,
            difficulty = diffTier,
            seed = room.seed,
            activeEvent = effectiveEvent
        )
    }

    // Track level-up across all screens + confetti popup + bonus timer
    var lastObservedLevel by remember(room.id) { mutableStateOf(currentRoomLevel) }
    var lastObservedBonus by remember(room.id) { mutableStateOf(room.bonusSecondsTotal) }
    var popupCompletedLevel by remember(room.id) { mutableStateOf<Long?>(null) }
    var popupBonusSec by remember(room.id) { mutableStateOf(0) }
    var popupNextLevel by remember(room.id) { mutableStateOf(currentRoomLevel) }
    var showConfettiPopup by remember(room.id) { mutableStateOf(false) }

    // Shared Match Countdown Timer (+bonusSecondsTotal added dynamically when all screens clear a level)
    val totalAllowedSec = (room.durationSec.coerceAtLeast(30L) + room.bonusSecondsTotal).toInt()
    var onlineTimeRemainingSec by remember(room.id) { mutableStateOf(totalAllowedSec) }
    var expiredReported by remember(room.id) { mutableStateOf(false) }

    LaunchedEffect(room.id, room.status, room.startedAtMillis, totalAllowedSec) {
        if (room.status != "PLAYING") {
            onlineTimeRemainingSec = totalAllowedSec
            expiredReported = false
            return@LaunchedEffect
        }
        while (room.status == "PLAYING") {
            if (room.startedAtMillis > 0L) {
                val elapsed = ((System.currentTimeMillis() - room.startedAtMillis) / 1000L).coerceAtLeast(0L)
                val left = (totalAllowedSec - elapsed.toInt()).coerceAtLeast(0)
                onlineTimeRemainingSec = left
                if (left <= 0 && !expiredReported) {
                    expiredReported = true
                    onTimerExpired()
                    break
                }
            }
            delay(500L)
        }
    }

    // Fall back gracefully if participant snapshot is still syncing right at room join
    val effectiveParticipants = remember(participants, room, allPlayers) {
        if (participants.isNotEmpty()) {
            participants
        } else {
            buildList {
                add(
                    MatchParticipant(
                        id = room.hostUid,
                        userId = room.hostUid,
                        username = room.hostName,
                        level = room.hostLevel,
                        role = room.hostRole,
                        badges = room.hostBadges,
                        score = room.hostScore,
                        removedIds = room.hostRemovedIds,
                        lastArrowId = room.hostLastArrowId
                    )
                )
                if (!room.guestUid.isNullOrBlank()) {
                    add(
                        MatchParticipant(
                            id = room.guestUid,
                            userId = room.guestUid,
                            username = room.guestName ?: "Player 2",
                            level = room.guestLevel ?: 1L,
                            role = room.guestRole ?: PlayerRole.PLAYER.name,
                            badges = room.guestBadges,
                            score = room.guestScore,
                            removedIds = room.guestRemovedIds,
                            lastArrowId = room.guestLastArrowId
                        )
                    )
                }
            }
        }
    }

    val meParticipant = effectiveParticipants.firstOrNull { it.userId == profile.userId }
    val opponentParticipants = effectiveParticipants.filter { it.userId != profile.userId }
    val opponentSlotCount = (maxScreens - 1).coerceAtLeast(1)

    // Your interactive board (optimistically tracks local taps + Firestore state; resets cleanly per shared level)
    var localRemovedIds by remember(room.id, currentRoomLevel) { mutableStateOf(emptySet<Int>()) }
    val myRemovedIdsFromCloud = meParticipant?.removedIds.orEmpty()
    val myRemovedSet = remember(myRemovedIdsFromCloud) { myRemovedIdsFromCloud.map { it.toInt() }.toSet() }
    val combinedMyRemoved = remember(localRemovedIds, myRemovedSet) { localRemovedIds + myRemovedSet }
    val myBoard = remember(baseBoard, combinedMyRemoved) {
        baseBoard.copy(arrows = baseBoard.arrows.filterNot { it.id in combinedMyRemoved })
    }
    var mySlidingArrow by remember(room.id) { mutableStateOf<MazeArrow?>(null) }
    var myBlockedArrowId by remember(room.id) { mutableStateOf<Int?>(null) }
    val myScore = meParticipant?.score ?: 0L
    val iClearedCurrentLevel = (meParticipant?.clearedBoard == true) || myBoard.arrows.isEmpty()

    LaunchedEffect(currentRoomLevel, room.bonusSecondsTotal) {
        if (currentRoomLevel > lastObservedLevel) {
            val prevLvl = lastObservedLevel
            val deltaBonus = (room.bonusSecondsTotal - lastObservedBonus).toInt()
                .coerceAtLeast(diffTier.levelClearBonusSec)
            lastObservedLevel = currentRoomLevel
            lastObservedBonus = room.bonusSecondsTotal
            localRemovedIds = emptySet()
            popupCompletedLevel = prevLvl
            popupBonusSec = deltaBonus
            popupNextLevel = currentRoomLevel
            showConfettiPopup = true
            delay(1850L)
            showConfettiPopup = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EventAtmosphereBackground(activeEvent = effectiveEvent)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val isWide = maxWidth > maxHeight

            val headerBar: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EventAnnouncementBanner(
                        activeEvent = effectiveEvent,
                        timeRemainingSec = if (activeEvent == effectiveEvent && eventSecondsRemaining > 0) eventSecondsRemaining else null
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.back,
                                    tint = if (isEventActive) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Text(
                                text = "$maxScreens Screens • ${room.difficulty} Lv.$currentRoomLevel • ${onlineTimeRemainingSec}s",
                                style = MaterialTheme.typography.titleSmall,
                                color = when {
                                    onlineTimeRemainingSec <= 10 && room.status == "PLAYING" -> DemonCrimson
                                    isEventActive -> Color.White
                                    else -> MaterialTheme.colorScheme.onBackground
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = if (room.status == "PLAYING") EmeraldVictory.copy(alpha = 0.22f) else CoralTitle.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = if (room.status == "WAITING") "${effectiveParticipants.size}/$maxScreens JOINED" else room.status,
                                color = if (room.status == "PLAYING") EmeraldVictory else CoralTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Opponents Grid (1 to 5 locked live screens — CAN'T PLAY on opponent screens!)
            val opponentsSection: @Composable (Modifier) -> Unit = { mod ->
                val cols = when {
                    opponentSlotCount == 1 -> 1
                    opponentSlotCount <= 4 -> 2
                    else -> if (isWide) 3 else 2
                }
                val rows = (opponentSlotCount + cols - 1) / cols
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until cols) {
                                val slotIdx = r * cols + c
                                if (slotIdx < opponentSlotCount) {
                                    val opp = opponentParticipants.getOrNull(slotIdx)
                                    OpponentScreenSlot(
                                        roomId = room.id,
                                        currentRoomLevel = currentRoomLevel,
                                        slotNumber = slotIdx + 2,
                                        roomStatus = room.status,
                                        opponent = opp,
                                        baseBoard = baseBoard,
                                        skinId = profile.equippedSkin,
                                        allPlayers = allPlayers,
                                        customBadges = customBadges,
                                        isEventActive = isEventActive,
                                        compact = opponentSlotCount > 1,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Your Interactive Screen
            val mySection: @Composable (Modifier) -> Unit = { mod ->
                Surface(
                    color = if (isEventActive) Color.Black.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = mod
                        .border(1.5.dp, EmeraldVictory.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.username,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isEventActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    RoleBadgePill(profile.playerRole)
                                }
                                Text(
                                    text = "Lv.${profile.level} • Score: $myScore • ${myBoard.arrows.size} left",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isEventActive) effectiveEvent.accentColor else ElectricBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = EmeraldVictory.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = if (room.status == "PLAYING") "YOUR SCREEN • LIVE" else "YOUR SCREEN",
                                    color = EmeraldVictory,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (profile.badges.isNotEmpty()) {
                            LobbyBadgesRow(badges = profile.badges.distinct(), customBadges = customBadges)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            ArrowMazeBoardView(
                                board = myBoard,
                                skinId = profile.equippedSkin,
                                slidingArrow = mySlidingArrow,
                                blockedArrowId = myBlockedArrowId,
                                interactive = room.status == "PLAYING" && !iClearedCurrentLevel,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("my_online_board"),
                                onArrowTapOrSwipe = { arrow ->
                                    if (room.status != "PLAYING" || iClearedCurrentLevel) return@ArrowMazeBoardView
                                    if (!ArrowMazeGenerator.isArrowBlocked(arrow, myBoard.arrows)) {
                                        val newRemovedSet = combinedMyRemoved + arrow.id
                                        val clearedMyBoard = newRemovedSet.size >= baseBoard.arrows.size
                                        localRemovedIds = newRemovedSet
                                        mySlidingArrow = arrow
                                        onSubmitMove(
                                            arrow,
                                            100L * arrow.rarity.scoreMultiplier,
                                            newRemovedSet.map { it.toLong() },
                                            clearedMyBoard
                                        )
                                        scope.launch {
                                            delay(330L)
                                            mySlidingArrow = null
                                        }
                                    } else {
                                        onBlockedTap()
                                        myBlockedArrowId = arrow.id
                                        scope.launch {
                                            delay(280L)
                                            myBlockedArrowId = null
                                        }
                                    }
                                }
                            )
                            if (room.status == "PLAYING" && iClearedCurrentLevel && !showConfettiPopup) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "LEVEL $currentRoomLevel CLEARED!\nWaiting for all other screens...",
                                        color = EmeraldVictory,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                            if (room.status == "WAITING") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isOwnerPrivileged && room.id.startsWith("owner_local_")) {
                                                "Owner Multi-Player Room Ready (${profile.username})"
                                            } else {
                                                "Waiting for players (${effectiveParticipants.size}/$maxScreens joined)"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        if (room.hostUid == profile.userId && (effectiveParticipants.size >= 2 || (isOwnerPrivileged && room.id.startsWith("owner_local_")))) {
                                            Button(
                                                onClick = onStartEarly,
                                                modifier = Modifier.testTag("start_online_match_now_button")
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                                Spacer(Modifier.size(6.dp))
                                                Text(
                                                    if (room.id.startsWith("owner_local_")) "Start Owner Match Now"
                                                    else "Start Match Now (${effectiveParticipants.size}/$maxScreens)"
                                                )
                                            }
                                        }
                                        OutlinedButton(onClick = onBack) {
                                            Text("Cancel & Leave Room")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    headerBar()
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        mySection(Modifier.weight(0.9f).fillMaxHeight())
                        opponentsSection(Modifier.weight(1.1f).fillMaxHeight())
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    headerBar()
                    opponentsSection(Modifier.weight(if (opponentSlotCount > 2) 1.25f else 1f).fillMaxWidth())
                    mySection(Modifier.weight(1f).fillMaxWidth())
                }
            }

            if (room.status == "FINISHED") {
                val standings = effectiveParticipants.sortedByDescending { it.score }
                val topScore = standings.firstOrNull()?.score ?: 0L
                val topPlayers = standings.filter { it.score == topScore }
                val winnerHeadline = when {
                    topPlayers.size == 1 && topPlayers.first().userId == profile.userId -> "You Win!"
                    topPlayers.size == 1 -> "${topPlayers.first().username} Wins!"
                    else -> "Draw Match!"
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = winnerHeadline,
                                style = MaterialTheme.typography.headlineMedium,
                                color = CoralTitle,
                                fontWeight = FontWeight.Bold
                            )
                            standings.forEachIndexed { idx, p ->
                                Text(
                                    text = "#${idx + 1} ${p.username}: ${p.score}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (p.userId == profile.userId) ElectricBlue else MoltenGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                                Text("Back to Lobby")
                            }
                        }
                    }
                }
            }
        }

        LevelCompletedConfettiOverlay(
            completedLevel = popupCompletedLevel,
            bonusSeconds = popupBonusSec,
            visible = showConfettiPopup,
            nextLevel = popupNextLevel
        )
    }
}

@Composable
private fun OpponentScreenSlot(
    roomId: String,
    currentRoomLevel: Long,
    slotNumber: Int,
    roomStatus: String,
    opponent: MatchParticipant?,
    baseBoard: ArrowMazeBoard,
    skinId: String,
    allPlayers: List<LeaderboardEntry>,
    customBadges: List<CustomBadge>,
    isEventActive: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val oppEntry = opponent?.let { o -> allPlayers.firstOrNull { it.userId == o.userId } }
    val oppRole = PlayerRole.fromRaw(oppEntry?.role ?: opponent?.role)
    val oppLevel = maxOf(opponent?.level ?: 1L, oppEntry?.level ?: 1L)
    val oppBadges = if (opponent != null) {
        (if (opponent.badges.isNotEmpty()) opponent.badges else oppEntry?.badges.orEmpty()).distinct()
    } else emptyList()

    val oppRemovedSet = remember(opponent?.removedIds, currentRoomLevel) {
        opponent?.removedIds.orEmpty().map { it.toInt() }.toSet()
    }
    val oppBoard = remember(baseBoard, oppRemovedSet) {
        baseBoard.copy(arrows = baseBoard.arrows.filterNot { it.id in oppRemovedSet })
    }
    var oppSlidingArrow by remember(roomId, opponent?.userId, currentRoomLevel) { mutableStateOf<MazeArrow?>(null) }
    var lastSeenOppArrowId by remember(roomId, opponent?.userId, currentRoomLevel) { mutableStateOf<Long?>(null) }

    LaunchedEffect(opponent?.lastArrowId) {
        val lastId = opponent?.lastArrowId
        if (lastId != null && lastId != lastSeenOppArrowId) {
            lastSeenOppArrowId = lastId
            val arrowObj = baseBoard.arrows.firstOrNull { it.id.toLong() == lastId }
            if (arrowObj != null) {
                oppSlidingArrow = arrowObj
                delay(320L)
                oppSlidingArrow = null
            }
        }
    }

    Surface(
        color = if (isEventActive) Color.Black.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(1.2.dp, CoralTitle.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked opponent screen — cannot play here",
                            tint = CoralTitle,
                            modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                        )
                        Text(
                            text = opponent?.username ?: "Slot #$slotNumber",
                            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                            color = if (isEventActive) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (opponent != null) {
                            RoleBadgePill(oppRole)
                        }
                    }
                    Text(
                        text = if (opponent != null) "Lv.$oppLevel • ${opponent.score} pts • ${oppBoard.arrows.size} left" else "Waiting for player...",
                        fontSize = if (compact) 10.sp else 12.sp,
                        color = MoltenGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = CoralTitle.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = if (opponent == null) "EMPTY" else "CAN'T PLAY",
                        color = CoralTitle,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (opponent != null && oppBadges.isNotEmpty()) {
                LobbyBadgesRow(badges = oppBadges, customBadges = customBadges)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (opponent == null || roomStatus == "WAITING") {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (opponent == null) {
                            CircularProgressIndicator(color = CoralTitle, modifier = Modifier.size(if (compact) 20.dp else 28.dp))
                        } else {
                            RoleBadgePill(oppRole)
                        }
                        Text(
                            text = if (opponent == null) {
                                "Waiting for signed-in player to join..."
                            } else {
                                "${opponent.username} Ready! (Locked Screen)"
                            },
                            fontSize = if (compact) 11.sp else 13.sp,
                            color = if (opponent == null) CoralTitle else EmeraldVictory,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    ArrowMazeBoardView(
                        board = oppBoard,
                        skinId = skinId,
                        slidingArrow = oppSlidingArrow,
                        blockedArrowId = null,
                        interactive = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("opponent_locked_board_$slotNumber"),
                        onArrowTapOrSwipe = {}
                    )
                    if (opponent.clearedBoard) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "CLEARED!",
                                color = EmeraldVictory,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyBadgesRow(
    badges: List<String>,
    customBadges: List<CustomBadge>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = "Badges",
            tint = MoltenGold,
            modifier = Modifier.size(16.dp)
        )
        badges.forEach { badgeName ->
            val badgeObj = customBadges.firstOrNull { it.name.equals(badgeName, ignoreCase = true) }
                ?: CustomBadge(name = badgeName, description = badgeName, iconKey = badgeName.lowercase())
            Surface(
                color = MoltenGold.copy(alpha = 0.14f),
                shape = RoundedCornerShape(99.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BadgeAvatar(badge = badgeObj, size = 18.dp)
                    Text(
                        text = badgeName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
