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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.People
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.model.ArrowMazeGenerator
import com.example.model.CustomBadge
import com.example.model.DifficultyTier
import com.example.model.LeaderboardEntry
import com.example.model.MatchRoom
import com.example.model.MazeArrow
import com.example.model.PlayerRole
import com.example.ui.components.ArrowMazeBoardView
import com.example.ui.components.BadgeAvatar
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
    openRooms: List<MatchRoom>,
    allPlayers: List<LeaderboardEntry>,
    customBadges: List<CustomBadge>,
    isGoogleSignedIn: Boolean,
    onSelectDifficulty: (DifficultyTier) -> Unit,
    onSelectLevel: (Long) -> Unit,
    onRandomize: () -> Unit,
    onStartLocalDuel: (String) -> Unit,
    onCreateOnlineRoom: () -> Unit,
    onJoinOnlineRoom: (MatchRoom) -> Unit,
    onBack: () -> Unit
) {
    var p2Name by remember { mutableStateOf("Player 2") }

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
                .widthIn(max = 620.dp)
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

            // Difficulty & Level Picker
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                    Text("${strings.level}: $selectedLevel", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = selectedLevel.toFloat(),
                        onValueChange = { onSelectLevel(it.toLong()) },
                        valueRange = 1f..40f
                    )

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

            // Primary Online 2-Screen Live Match (Real Players Only)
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
                            "${strings.onlineMatchLobby} • Live 2-Screen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Wait for a real player to click Join, or join an open player below. The opponent's screen is locked and shows their live moves!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onCreateOnlineRoom,
                        enabled = isGoogleSignedIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_online_room_button")
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = if (isGoogleSignedIn) {
                                "${strings.createMatch} (${selectedDifficulty.displayName} Lv.$selectedLevel)"
                            } else {
                                strings.connectGoogle
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (openRooms.isNotEmpty()) {
                        openRooms.forEach { room ->
                            val isMine = room.hostUid == myUserId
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
                                                text = "Lv.$hostLevel • ${room.difficulty} • Match Lv.${room.startLevel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isMine) {
                                            OutlinedButton(
                                                onClick = { onJoinOnlineRoom(room) },
                                                modifier = Modifier.testTag("open_own_room_button")
                                            ) {
                                                Text("Waiting...")
                                            }
                                        } else {
                                            Button(
                                                onClick = { onJoinOnlineRoom(room) },
                                                modifier = Modifier.testTag("join_room_button_${room.id}")
                                            ) {
                                                Text(strings.joinMatch)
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
                            text = "No open rooms yet — tap Create Room to wait for a real player!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Secondary Offline Practice on Same Device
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
                            "Same-Device Practice (Offline)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = p2Name,
                        onValueChange = { p2Name = it },
                        label = { Text("${strings.playerTwo} Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onStartLocalDuel(p2Name) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_local_duel_button")
                    ) {
                        Text(
                            "Start Offline Split Practice (${selectedDifficulty.displayName} Lv.$selectedLevel)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LocalTwoScreenDuelScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    duelState: LocalDuelState,
    canAccessStaffCommands: Boolean,
    onArrowTapPlayer1: (MazeArrow) -> Unit,
    onArrowTapPlayer2: (MazeArrow) -> Unit,
    onTogglePause: () -> Unit,
    onOpenOwnerCommands: () -> Unit,
    onRematch: () -> Unit,
    onExitMatch: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    BackHandler { onExitMatch() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        val isWide = maxWidth > maxHeight

        val p2Panel: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod.rotate(if (isWide) 0f else 180f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${duelState.player2.name}: ${duelState.player2.score}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MoltenGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${duelState.player2.combo}x", style = MaterialTheme.typography.labelMedium)
                }
                ArrowMazeBoardView(
                    board = duelState.player2.board,
                    skinId = profile.equippedSkin,
                    slidingArrow = duelState.player2.slidingArrow,
                    blockedArrowId = duelState.player2.blockedArrowId,
                    modifier = Modifier.weight(1f),
                    onArrowTapOrSwipe = onArrowTapPlayer2
                )
            }
        }

        val p1Panel: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${duelState.player1.name}: ${duelState.player1.score}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${duelState.player1.combo}x", style = MaterialTheme.typography.labelMedium)
                }
                ArrowMazeBoardView(
                    board = duelState.player1.board,
                    skinId = profile.equippedSkin,
                    slidingArrow = duelState.player1.slidingArrow,
                    blockedArrowId = duelState.player1.blockedArrowId,
                    modifier = Modifier.weight(1f),
                    onArrowTapOrSwipe = onArrowTapPlayer1
                )
            }
        }

        val dividerBar: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${duelState.difficulty.displayName} Lv.${duelState.startLevel} • ${duelState.timeRemainingSec}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = CoralTitle,
                    fontWeight = FontWeight.Bold
                )
                Box {
                    IconButton(onClick = {
                        if (!duelState.isPaused && !duelState.isFinished) onTogglePause()
                        menuExpanded = true
                    }) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Menu")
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

        if (isWide) {
            Column(modifier = Modifier.fillMaxSize()) {
                dividerBar()
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    p1Panel(Modifier.weight(1f).fillMaxHeight())
                    p2Panel(Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                p2Panel(Modifier.weight(1f).fillMaxWidth())
                dividerBar()
                p1Panel(Modifier.weight(1f).fillMaxWidth())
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(duelState.winnerText ?: "Match Over", style = MaterialTheme.typography.headlineMedium, color = CoralTitle)
                        Text("${duelState.player1.name}: ${duelState.player1.score}", style = MaterialTheme.typography.titleMedium)
                        Text("${duelState.player2.name}: ${duelState.player2.score}", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = onRematch, modifier = Modifier.fillMaxWidth()) { Text(strings.playAgain) }
                        OutlinedButton(onClick = onExitMatch, modifier = Modifier.fillMaxWidth()) { Text(strings.exitGame) }
                    }
                }
            }
        }
    }
}

@Composable
fun OnlineMatchArenaScreen(
    strings: AppStrings,
    profile: LeaderboardEntry,
    room: MatchRoom?,
    allPlayers: List<LeaderboardEntry>,
    customBadges: List<CustomBadge>,
    onSubmitMove: (MazeArrow, Long, List<Long>, Boolean) -> Unit,
    onBlockedTap: () -> Unit,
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

    val isHost = room.hostUid == profile.userId
    val hostEntry = allPlayers.firstOrNull { it.userId == room.hostUid }
    val guestEntry = room.guestUid?.let { gid -> allPlayers.firstOrNull { it.userId == gid } }

    val oppName = if (isHost) room.guestName else room.hostName
    val oppLevel = if (isHost) (room.guestLevel ?: guestEntry?.level) else maxOf(room.hostLevel, hostEntry?.level ?: 1L)
    val oppRole = PlayerRole.fromRaw(if (isHost) (guestEntry?.role ?: room.guestRole) else (hostEntry?.role ?: room.hostRole))
    val oppBadges = if (isHost) {
        (if (room.guestBadges.isNotEmpty()) room.guestBadges else guestEntry?.badges.orEmpty()).distinct()
    } else {
        (if (room.hostBadges.isNotEmpty()) room.hostBadges else hostEntry?.badges.orEmpty()).distinct()
    }
    val oppScore = if (isHost) room.guestScore else room.hostScore
    val oppRemovedIds = if (isHost) room.guestRemovedIds else room.hostRemovedIds
    val oppLastArrowId = if (isHost) room.guestLastArrowId else room.hostLastArrowId

    val myRole = profile.playerRole
    val myBadges = profile.badges.distinct()
    val myScore = if (isHost) room.hostScore else room.guestScore
    val myRemovedIds = if (isHost) room.hostRemovedIds else room.guestRemovedIds

    val baseBoard = remember(room.id, room.seed, room.startLevel, room.difficulty) {
        ArrowMazeGenerator.generateSolvableMaze(
            level = room.startLevel,
            difficulty = DifficultyTier.fromRaw(room.difficulty),
            seed = room.seed
        )
    }

    // Opponent live board (read-only) + slither exit animation synced from Firestore oppLastArrowId
    val oppRemovedSet = remember(oppRemovedIds) { oppRemovedIds.map { it.toInt() }.toSet() }
    val oppBoard = remember(baseBoard, oppRemovedSet) {
        baseBoard.copy(arrows = baseBoard.arrows.filterNot { it.id in oppRemovedSet })
    }
    var oppSlidingArrow by remember(room.id) { mutableStateOf<MazeArrow?>(null) }
    var lastSeenOppArrowId by remember(room.id) { mutableStateOf<Long?>(null) }

    LaunchedEffect(oppLastArrowId) {
        if (oppLastArrowId != null && oppLastArrowId != lastSeenOppArrowId) {
            lastSeenOppArrowId = oppLastArrowId
            val arrowObj = baseBoard.arrows.firstOrNull { it.id.toLong() == oppLastArrowId }
            if (arrowObj != null) {
                oppSlidingArrow = arrowObj
                delay(320L)
                oppSlidingArrow = null
            }
        }
    }

    // Your interactive board (optimistically tracks local taps + Firestore state)
    var localRemovedIds by remember(room.id) { mutableStateOf(emptySet<Int>()) }
    val myRemovedSet = remember(myRemovedIds) { myRemovedIds.map { it.toInt() }.toSet() }
    val combinedMyRemoved = remember(localRemovedIds, myRemovedSet) { localRemovedIds + myRemovedSet }
    val myBoard = remember(baseBoard, combinedMyRemoved) {
        baseBoard.copy(arrows = baseBoard.arrows.filterNot { it.id in combinedMyRemoved })
    }
    var mySlidingArrow by remember(room.id) { mutableStateOf<MazeArrow?>(null) }
    var myBlockedArrowId by remember(room.id) { mutableStateOf<Int?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        val isWide = maxWidth > maxHeight

        // Opponent Screen (Locked — cannot play on this screen, watch opponent's real-time moves)
        val opponentPanel: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                modifier = mod
                    .border(1.5.dp, CoralTitle.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked opponent screen",
                                    tint = CoralTitle,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = oppName ?: "Waiting for real player...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (oppName != null) {
                                    RoleBadgePill(oppRole)
                                }
                            }
                            Text(
                                text = if (oppLevel != null) "Lv.$oppLevel • Score: $oppScore" else "Waiting for join...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MoltenGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = CoralTitle.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = if (room.status == "WAITING") "WAITING" else "OPPONENT • LOCKED",
                                color = CoralTitle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (oppBadges.isNotEmpty()) {
                        LobbyBadgesRow(badges = oppBadges, customBadges = customBadges)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (room.status == "WAITING") {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = CoralTitle, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Waiting for a real player to click Join...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CoralTitle,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "You can't play on this screen. Once another player joins, their live arrows will clear right here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            ArrowMazeBoardView(
                                board = oppBoard,
                                skinId = profile.equippedSkin,
                                slidingArrow = oppSlidingArrow,
                                blockedArrowId = null,
                                interactive = false,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("opponent_locked_board"),
                                onArrowTapOrSwipe = {}
                            )
                        }
                    }
                }
            }
        }

        // Your Screen (Interactive when PLAYING, locked while waiting for opponent)
        val myPanel: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(18.dp),
                modifier = mod
                    .border(1.5.dp, EmeraldVictory.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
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
                                    fontWeight = FontWeight.Bold
                                )
                                RoleBadgePill(myRole)
                            }
                            Text(
                                text = "Lv.${profile.level} • Score: $myScore",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = EmeraldVictory.copy(alpha = 0.14f),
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

                    if (myBadges.isNotEmpty()) {
                        LobbyBadgesRow(badges = myBadges, customBadges = customBadges)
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
                            interactive = room.status == "PLAYING",
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("my_online_board"),
                            onArrowTapOrSwipe = { arrow ->
                                if (room.status != "PLAYING") return@ArrowMazeBoardView
                                if (!ArrowMazeGenerator.isArrowBlocked(arrow, myBoard.arrows)) {
                                    val newRemovedSet = combinedMyRemoved + arrow.id
                                    val finished = newRemovedSet.size >= baseBoard.arrows.size
                                    localRemovedIds = newRemovedSet
                                    mySlidingArrow = arrow
                                    onSubmitMove(
                                        arrow,
                                        100L * arrow.rarity.scoreMultiplier,
                                        newRemovedSet.map { it.toLong() },
                                        finished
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
                        if (room.status == "WAITING") {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Your board unlocks when a real player joins!",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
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

        val headerAndStatusBar: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                    Text(
                        text = "${room.difficulty} Lv.${room.startLevel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Opp: ${oppBoard.arrows.size}  |  You: ${myBoard.arrows.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CoralTitle,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (isWide) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                headerAndStatusBar()
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    myPanel(Modifier.weight(1f).fillMaxHeight())
                    opponentPanel(Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                headerAndStatusBar()
                opponentPanel(Modifier.weight(1f).fillMaxWidth())
                myPanel(Modifier.weight(1f).fillMaxWidth())
            }
        }

        if (room.status == "FINISHED") {
            val winnerHeadline = when {
                myScore > oppScore -> "You Win!"
                oppScore > myScore -> "${oppName ?: "Opponent"} Wins!"
                room.winnerUid == profile.userId -> "You Win!"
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
                        Text(
                            text = "${profile.username}: $myScore",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${oppName ?: "Opponent"}: $oppScore",
                            style = MaterialTheme.typography.titleMedium,
                            color = MoltenGold,
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text("Back to Lobby")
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
