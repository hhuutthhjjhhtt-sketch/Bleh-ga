package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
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
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.playMatch, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.chooseDifficulty, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        modifier = Modifier.fillMaxWidth().testTag("random_difficulty_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, tint = MoltenGold)
                        Spacer(Modifier.size(8.dp))
                        Text(strings.randomDifficultyLevel)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.People, contentDescription = null, tint = CoralTitle)
                        Text(strings.twoScreenLocalDuel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = p2Name,
                        onValueChange = { p2Name = it },
                        label = { Text("${strings.playerTwo} Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onStartLocalDuel(p2Name) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("start_local_duel_button")
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Start 2-Screen Match (${selectedDifficulty.displayName} Lv.$selectedLevel)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldVictory)
                        Text(strings.onlineMatchLobby, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCreateOnlineRoom,
                        enabled = isGoogleSignedIn,
                        modifier = Modifier.fillMaxWidth().testTag("create_online_room_button")
                    ) {
                        Text(if (isGoogleSignedIn) strings.createMatch else strings.connectGoogle)
                    }
                    if (openRooms.isNotEmpty()) {
                        openRooms.forEach { room ->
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
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(room.hostName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                RoleBadgePill(hostRole)
                                            }
                                            Text(
                                                text = "Host Lv.$hostLevel • ${room.difficulty} • Match Lv.${room.startLevel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(onClick = { onJoinOnlineRoom(room) }) {
                                            Text(strings.joinMatch)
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
                            text = "No open rooms yet — tap Create Match to host one and let players see your level, role & badges!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${duelState.player2.name}: ${duelState.player2.score}", style = MaterialTheme.typography.titleMedium, color = MoltenGold, fontWeight = FontWeight.Bold)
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${duelState.player1.name}: ${duelState.player1.score}", style = MaterialTheme.typography.titleMedium, color = ElectricBlue, fontWeight = FontWeight.Bold)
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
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
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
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
    onScoreDelta: (Long, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    BackHandler { onBack() }

    if (room == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Connecting to match room...", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    var board by remember(room.id, room.seed) {
        mutableStateOf(
            ArrowMazeGenerator.generateSolvableMaze(
                level = room.startLevel,
                difficulty = DifficultyTier.fromRaw(room.difficulty),
                seed = room.seed
            )
        )
    }
    var slidingArrow by remember(room.id) { mutableStateOf<MazeArrow?>(null) }
    var blockedArrowId by remember(room.id) { mutableStateOf<Int?>(null) }

    val hostEntry = allPlayers.firstOrNull { it.userId == room.hostUid }
    val hostLevel = maxOf(room.hostLevel, hostEntry?.level ?: 1L)
    val hostRole = PlayerRole.fromRaw(hostEntry?.role ?: room.hostRole)
    val hostBadges = (if (room.hostBadges.isNotEmpty()) room.hostBadges else hostEntry?.badges.orEmpty()).distinct()

    val guestEntry = room.guestUid?.let { gid -> allPlayers.firstOrNull { it.userId == gid } }
    val guestLevel = room.guestLevel ?: guestEntry?.level
    val guestRole = PlayerRole.fromRaw(guestEntry?.role ?: room.guestRole)
    val guestBadges = (if (room.guestBadges.isNotEmpty()) room.guestBadges else guestEntry?.badges.orEmpty()).distinct()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back) }
            Text("Online 1v1 • ${room.difficulty} Lv.${room.startLevel}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        // Player Comparison Header showing Username, Level, Role (Owner/Co-Owner/Admin), and Badges
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(room.hostName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            RoleBadgePill(hostRole)
                        }
                        Text("Lv.$hostLevel • Score: ${room.hostScore}", color = ElectricBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                    Surface(
                        color = CoralTitle.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = room.status,
                            color = CoralTitle,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (room.guestName != null) RoleBadgePill(guestRole)
                            Text(room.guestName ?: "Waiting...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (guestLevel != null) "Lv.$guestLevel • Score: ${room.guestScore}" else "Score: ${room.guestScore}",
                            color = MoltenGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (hostBadges.isNotEmpty() || guestBadges.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (hostBadges.isNotEmpty()) {
                            LobbyBadgesRow(badges = hostBadges, customBadges = customBadges, modifier = Modifier.weight(1f))
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        if (guestBadges.isNotEmpty()) {
                            LobbyBadgesRow(badges = guestBadges, customBadges = customBadges, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (room.status == "PLAYING") {
            ArrowMazeBoardView(
                board = board,
                skinId = profile.equippedSkin,
                slidingArrow = slidingArrow,
                blockedArrowId = blockedArrowId,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                onArrowTapOrSwipe = { arrow ->
                    if (!ArrowMazeGenerator.isArrowBlocked(arrow, board.arrows)) {
                        val remaining = board.arrows.filterNot { it.id == arrow.id }
                        val finished = remaining.isEmpty()
                        slidingArrow = arrow
                        board = board.copy(arrows = remaining)
                        onScoreDelta(100L * arrow.rarity.scoreMultiplier, finished)
                        scope.launch {
                            delay(330L)
                            slidingArrow = null
                        }
                    } else {
                        blockedArrowId = arrow.id
                        scope.launch {
                            delay(280L)
                            blockedArrowId = null
                        }
                    }
                }
            )
        } else {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                if (room.status == "WAITING") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = CoralTitle, modifier = Modifier.size(36.dp))
                            Text(
                                text = "Waiting for someone to join...",
                                style = MaterialTheme.typography.titleLarge,
                                color = CoralTitle,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(room.hostName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        RoleBadgePill(hostRole)
                                    }
                                    Text(
                                        text = "Level $hostLevel • ${room.difficulty} • Start Lv.${room.startLevel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hostBadges.isNotEmpty()) {
                                        LobbyBadgesRow(badges = hostBadges, customBadges = customBadges)
                                    } else {
                                        Text(
                                            text = "No badges equipped yet",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                                Text("Cancel & Leave Room")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Match Finished!",
                        style = MaterialTheme.typography.titleLarge,
                        color = CoralTitle,
                        fontWeight = FontWeight.Bold
                    )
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
