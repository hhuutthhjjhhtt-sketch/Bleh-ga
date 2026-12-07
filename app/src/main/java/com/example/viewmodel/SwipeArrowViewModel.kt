package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArcadeFeedback
import com.example.data.GameRepository
import com.example.data.LocalGuestStore
import com.example.data.LocalSettings
import com.example.model.AchievementCatalog
import com.example.model.ArrowMazeBoard
import com.example.model.ArrowMazeGenerator
import com.example.model.ArrowRarity
import com.example.model.CurrencyTier
import com.example.model.CustomBadge
import com.example.model.DailyRewardCatalog
import com.example.model.DifficultyTier
import com.example.model.GameEvent
import com.example.model.LeaderboardEntry
import com.example.model.MatchParticipant
import com.example.model.MatchRoom
import com.example.model.MazeArrow
import com.example.model.PlayerRole
import com.example.model.SkinCatalog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.random.Random

enum class AppScreen {
    AUTH,
    GOOGLE_HANDLE_PICKER,
    HOME,
    PLAY_LEVELS,
    PLAY_MATCH_SETUP,
    PLAY_MATCH_LOCAL_DUEL,
    PLAY_MATCH_ONLINE_ARENA,
    LEADERBOARDS,
    SHOP_EXCHANGE,
    SETTINGS,
    OWNER_COMMANDS
}

data class LevelCompletedPopupState(
    val completedLevel: Long,
    val bonusSeconds: Int,
    val nextLevel: Long
)

data class LevelsGameState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val currentLevel: Long = 1L,
    val difficulty: DifficultyTier = DifficultyTier.EASY,
    val board: ArrowMazeBoard = ArrowMazeBoard(4, emptyList(), 0),
    val slidingArrow: MazeArrow? = null,
    val blockedArrowId: Int? = null,
    val score: Long = 0L,
    val combo: Int = 0,
    val bestRunCombo: Int = 0,
    val lives: Int = 3,
    val earnedMoney: Long = 0L,
    val speedLabel: String = "1.0x",
    val levelTimeRemainingSec: Int = 25,
    val levelTimeMaxSec: Int = 25,
    val lastFeedback: String? = null,
    val forcedRarity: ArrowRarity? = null,
    val completedLevelPopup: LevelCompletedPopupState? = null
)

data class SplitPlayerState(
    val name: String,
    val board: ArrowMazeBoard = ArrowMazeBoard(4, emptyList(), 0),
    val slidingArrow: MazeArrow? = null,
    val blockedArrowId: Int? = null,
    val score: Long = 0L,
    val combo: Int = 0,
    val clearedCurrentLevel: Boolean = false
)

data class LocalDuelState(
    val difficulty: DifficultyTier = DifficultyTier.EASY,
    val startLevel: Long = 1L,
    val screenCount: Int = 2,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val timeRemainingSec: Int = 60,
    val players: List<SplitPlayerState> = listOf(SplitPlayerState("Player 1"), SplitPlayerState("Player 2")),
    val winnerText: String? = null,
    val completedLevelPopup: LevelCompletedPopupState? = null
)

class SwipeArrowViewModel(
    private val repository: GameRepository,
    private val localStore: LocalGuestStore,
    private val feedback: ArcadeFeedback
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(AppScreen.AUTH)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeProfile = MutableStateFlow<LeaderboardEntry?>(null)
    val activeProfile: StateFlow<LeaderboardEntry?> = _activeProfile.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isGoogleSignedIn = MutableStateFlow(false)
    val isGoogleSignedIn: StateFlow<Boolean> = _isGoogleSignedIn.asStateFlow()

    private val _dailyClaimInfo = MutableStateFlow(0L to 0L)
    val dailyClaimInfo: StateFlow<Pair<Long, Long>> = _dailyClaimInfo.asStateFlow()

    val settings: StateFlow<LocalSettings> = localStore.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        LocalSettings()
    )

    private val _cloudLeaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    private val _cloudBadges = MutableStateFlow<List<CustomBadge>>(emptyList())
    private val _openMatchRooms = MutableStateFlow<List<MatchRoom>>(emptyList())
    val openMatchRooms: StateFlow<List<MatchRoom>> = _openMatchRooms.asStateFlow()

    private val _activeOnlineRoom = MutableStateFlow<MatchRoom?>(null)
    val activeOnlineRoom: StateFlow<MatchRoom?> = _activeOnlineRoom.asStateFlow()

    private val _activeOnlineParticipants = MutableStateFlow<List<MatchParticipant>>(emptyList())
    val activeOnlineParticipants: StateFlow<List<MatchParticipant>> = _activeOnlineParticipants.asStateFlow()

    val allPlayersDirectory: StateFlow<List<LeaderboardEntry>> = combine(
        _cloudLeaderboard,
        localStore.observeGuestProfiles()
    ) { cloud, guests ->
        val merged = LinkedHashMap<String, LeaderboardEntry>()
        cloud.forEach { merged[it.usernameLower] = it }
        guests.forEach { g ->
            if (!merged.containsKey(g.usernameLower)) merged[g.usernameLower] = g
        }
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val realGlobalLeaderboard: StateFlow<List<LeaderboardEntry>> = combine(
        _cloudLeaderboard,
        localStore.observeGuestProfiles(),
        _activeProfile
    ) { cloud, guests, active ->
        val merged = LinkedHashMap<String, LeaderboardEntry>()
        cloud.forEach { merged[it.usernameLower] = it }
        guests.forEach { g ->
            if (!merged.containsKey(g.usernameLower)) merged[g.usernameLower] = g
        }
        if (active != null) merged[active.usernameLower] = active
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customBadges: StateFlow<List<CustomBadge>> = combine(
        _cloudBadges,
        localStore.observeLocalCustomBadges()
    ) { cloud, local ->
        val merged = LinkedHashMap<String, CustomBadge>()
        local.forEach { merged[it.id] = it }
        cloud.forEach { merged[it.id] = it }
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _levelsState = MutableStateFlow(LevelsGameState())
    val levelsState: StateFlow<LevelsGameState> = _levelsState.asStateFlow()

    private val _duelState = MutableStateFlow(LocalDuelState())
    val duelState: StateFlow<LocalDuelState> = _duelState.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(DifficultyTier.EASY)
    val selectedDifficulty: StateFlow<DifficultyTier> = _selectedDifficulty.asStateFlow()

    private val _selectedMatchLevel = MutableStateFlow(1L)
    val selectedMatchLevel: StateFlow<Long> = _selectedMatchLevel.asStateFlow()

    private val _selectedScreenCount = MutableStateFlow(2)
    val selectedScreenCount: StateFlow<Int> = _selectedScreenCount.asStateFlow()

    private val _activeEvent = MutableStateFlow(GameEvent.NONE)
    val activeEvent: StateFlow<GameEvent> = _activeEvent.asStateFlow()

    private val _eventSecondsRemaining = MutableStateFlow(0)
    val eventSecondsRemaining: StateFlow<Int> = _eventSecondsRemaining.asStateFlow()

    private val _ownerCommandsTab = MutableStateFlow(0)
    val ownerCommandsTab: StateFlow<Int> = _ownerCommandsTab.asStateFlow()

    private var cloudListenersJob: Job? = null
    private var onlineRoomJob: Job? = null
    private var onlineParticipantsJob: Job? = null
    private var levelsTimerJob: Job? = null
    private var duelTimerJob: Job? = null
    private var eventTickerJob: Job? = null

    init {
        viewModelScope.launch {
            val guestName = localStore.activeGuestNameFlow.first()
            if (!guestName.isNullOrBlank() && !_isGoogleSignedIn.value) {
                val existingGuest = localStore.loginExistingGuest(guestName)
                if (existingGuest != null) {
                    _activeProfile.value = existingGuest
                    _dailyClaimInfo.value = localStore.getGuestDailyInfo()
                    _currentScreen.value = AppScreen.HOME
                }
            }
        }
        startEventCycleTicker()
    }

    private fun startEventCycleTicker() {
        eventTickerJob?.cancel()
        eventTickerJob = viewModelScope.launch {
            var idleTicks = 0
            var nextEventIndex = 0
            val eventRotation = listOf(
                GameEvent.CELESTIAL,
                GameEvent.GOLDEN_RUSH,
                GameEvent.RAINBOW_STORM,
                GameEvent.VOID_ECLIPSE
            )
            while (true) {
                delay(1000L)
                val cur = _activeEvent.value
                if (cur != GameEvent.NONE) {
                    val left = _eventSecondsRemaining.value - 1
                    if (left <= 0) {
                        _activeEvent.value = GameEvent.NONE
                        _eventSecondsRemaining.value = 0
                        idleTicks = 0
                    } else {
                        _eventSecondsRemaining.value = left
                    }
                } else {
                    if (_activeProfile.value != null) {
                        idleTicks++
                        if (idleTicks >= 75) {
                            idleTicks = 0
                            val chosen = eventRotation[nextEventIndex % eventRotation.size]
                            nextEventIndex++
                            triggerGameEvent(chosen, durationSec = 75, fromStaff = false)
                        }
                    }
                }
            }
        }
    }

    fun openOwnerCommands(initialTab: Int = 0) {
        if (!canAccessStaffCommands()) return
        _ownerCommandsTab.value = initialTab.coerceIn(0, 3)
        _currentScreen.value = AppScreen.OWNER_COMMANDS
    }

    fun setOwnerCommandsTab(tab: Int) {
        _ownerCommandsTab.value = tab.coerceIn(0, 3)
    }

    fun triggerGameEvent(event: GameEvent, durationSec: Int = 90, fromStaff: Boolean = true) {
        if (fromStaff && !canAccessStaffCommands()) return
        val safeDuration = if (event == GameEvent.NONE) 0 else durationSec.coerceIn(15, 300)
        _activeEvent.value = event
        _eventSecondsRemaining.value = safeDuration
        _statusBanner.value = if (event == GameEvent.NONE) {
            "Event cleared."
        } else {
            "${event.bannerText} (${safeDuration}s)"
        }
        val activeRoom = _activeOnlineRoom.value
        if (fromStaff && activeRoom != null) {
            if (activeRoom.id.startsWith("owner_local_")) {
                _activeOnlineRoom.value = activeRoom.copy(activeEvent = event.name)
            } else if (_isGoogleSignedIn.value) {
                viewModelScope.launch {
                    repository.updateMatchRoomEvent(activeRoom.id, event)
                }
            }
        }
    }

    fun savePendingEmailForLink(email: String) {
        viewModelScope.launch {
            localStore.savePendingEmailForLink(email)
        }
    }

    fun tryCompleteIncomingEmailLink(
        context: android.content.Context,
        incomingLink: String?
    ) {
        if (incomingLink.isNullOrBlank()) return
        if (!Firebase.auth.isSignInWithEmailLink(incomingLink)) return
        viewModelScope.launch {
            val savedEmail = localStore.getPendingEmailForLink()
            if (savedEmail.isNullOrBlank()) {
                _authError.value = "Enter your Gmail above and paste this verification link to finish signing in."
                return@launch
            }
            com.example.auth.GoogleAuthHelper.verifyGmailCodeAndSignIn(
                context = context,
                rawEmail = savedEmail,
                rawCodeOrLink = incomingLink,
                onAuthSuccess = {
                    viewModelScope.launch { localStore.savePendingEmailForLink(null) }
                    onFirebaseUserChanged(Firebase.auth.currentUser)
                },
                onError = { err -> _authError.value = err },
                scope = viewModelScope
            )
        }
    }

    fun onFirebaseUserChanged(user: FirebaseUser?) {
        if (user == null) {
            _isGoogleSignedIn.value = false
            stopCloudListeners()
            if (_activeProfile.value?.accountType == "google") {
                _activeProfile.value = null
                _currentScreen.value = AppScreen.AUTH
            }
        } else {
            _isGoogleSignedIn.value = true
            startCloudListeners()
            viewModelScope.launch {
                val res = repository.getMyLeaderboardEntry()
                val entry = res.getOrNull()
                val isOwnerEmail = user.isEmailVerified && user.email.equals("hhuutthhjjhhtt@gmail.com", ignoreCase = true)
                if (entry != null) {
                    val effectiveRole = if (isOwnerEmail) PlayerRole.OWNER else entry.playerRole
                    val ensuredBadges = PlayerRole.withRoleBadge(effectiveRole, entry.badges)
                    _activeProfile.value = entry.copy(role = effectiveRole.name, badges = ensuredBadges)
                    _currentScreen.value = AppScreen.HOME
                } else {
                    _currentScreen.value = AppScreen.GOOGLE_HANDLE_PICKER
                }
            }
        }
    }

    private fun startCloudListeners() {
        cloudListenersJob?.cancel()
        cloudListenersJob = viewModelScope.launch {
            launch {
                repository.observeLeaderboard()
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        Log.w("SwipeVM", "Leaderboard stream warning: ${fsErr?.message ?: err.message}")
                    }
                    .collect { list ->
                        _cloudLeaderboard.value = list
                        val currentId = _activeProfile.value?.id
                        if (!currentId.isNullOrBlank()) {
                            list.firstOrNull { it.id == currentId }?.let { matched ->
                                val expectedRoleBadge = matched.playerRole.roleBadgeName
                                if (expectedRoleBadge != null && !matched.badges.contains(expectedRoleBadge)) {
                                    val ensured = matched.copy(
                                        badges = PlayerRole.withRoleBadge(matched.playerRole, matched.badges)
                                    )
                                    persistProfileUpdate(ensured)
                                } else {
                                    _activeProfile.value = matched
                                }
                            }
                        }
                    }
            }
            launch {
                repository.observeCustomBadges()
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                    }
                    .collect { _cloudBadges.value = it }
            }
            launch {
                repository.observeOpenMatchRooms()
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                    }
                    .collect { _openMatchRooms.value = it }
            }
            launch {
                repository.observeMyPrivateProfile()
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                    }
                    .collect { priv ->
                        if (priv != null) {
                            _dailyClaimInfo.value = priv.lastDailyClaimDay to priv.dailyStreak
                        }
                    }
            }
        }
    }

    private fun stopCloudListeners() {
        cloudListenersJob?.cancel()
        cloudListenersJob = null
        onlineRoomJob?.cancel()
        onlineRoomJob = null
        onlineParticipantsJob?.cancel()
        onlineParticipantsJob = null
        _cloudLeaderboard.value = emptyList()
        _cloudBadges.value = emptyList()
        _openMatchRooms.value = emptyList()
        _activeOnlineParticipants.value = emptyList()
    }

    fun clearAuthError() { _authError.value = null }
    fun clearStatusBanner() { _statusBanner.value = null }

    private fun isValidHandle(name: String): Boolean {
        val clean = name.trim()
        return clean.length in 2..24 && clean.matches(Regex("^[a-zA-Z0-9_\\-]+$"))
    }

    fun submitGooglePlayerHandle(rawName: String, duplicateErrMsg: String, invalidErrMsg: String) {
        val clean = rawName.trim()
        if (!isValidHandle(clean)) {
            _authError.value = invalidErrMsg
            return
        }
        viewModelScope.launch {
            val avail = repository.isUsernameAvailable(clean)
            if (avail.getOrNull() == false) {
                _authError.value = duplicateErrMsg
                return@launch
            }
            val currentSettings = settings.value
            val reg = repository.registerGooglePlayerProfile(clean, currentSettings.countryCode, currentSettings.languageCode)
            reg.onSuccess { entry ->
                _authError.value = null
                _activeProfile.value = entry
                _currentScreen.value = AppScreen.HOME
            }.onFailure { err ->
                _authError.value = if (err.message == "DUPLICATE_NAME") duplicateErrMsg else (err.localizedMessage ?: "Registration failed")
            }
        }
    }

    fun enterAsGuest(
        rawName: String,
        duplicateErrMsg: String,
        anotherUserErrMsg: String,
        invalidErrMsg: String
    ) {
        val clean = rawName.trim()
        if (!isValidHandle(clean)) {
            _authError.value = invalidErrMsg
            return
        }
        viewModelScope.launch {
            val lower = clean.lowercase()
            val currentCountry = settings.value.countryCode
            val cloudMatch = _cloudLeaderboard.value.firstOrNull { it.usernameLower == lower }
            if (cloudMatch != null) {
                _authError.value = if (!cloudMatch.countryCode.equals(currentCountry, ignoreCase = true)) {
                    anotherUserErrMsg
                } else {
                    duplicateErrMsg
                }
                return@launch
            }
            val res = localStore.registerGuest(clean, currentCountry)
            res.onSuccess { guestEntry ->
                _authError.value = null
                _activeProfile.value = guestEntry
                _dailyClaimInfo.value = localStore.getGuestDailyInfo()
                _currentScreen.value = AppScreen.HOME
            }.onFailure { err ->
                _authError.value = if (err.message == "DIFFERENT_COUNTRY") anotherUserErrMsg else duplicateErrMsg
            }
        }
    }

    fun switchGuestAccount(usernameLower: String, anotherUserErrMsg: String) {
        viewModelScope.launch {
            val res = localStore.switchGuestWithCountryCheck(usernameLower, settings.value.countryCode)
            res.onSuccess { entry ->
                _authError.value = null
                _activeProfile.value = entry
                _dailyClaimInfo.value = localStore.getGuestDailyInfo()
                _currentScreen.value = AppScreen.HOME
            }.onFailure { err ->
                if (err.message == "DIFFERENT_COUNTRY") {
                    _authError.value = anotherUserErrMsg
                }
            }
        }
    }

    fun logoutGuest() {
        stopAllGameLoops()
        viewModelScope.launch {
            localStore.setActiveGuestName(null)
            _activeProfile.value = null
            _currentScreen.value = AppScreen.AUTH
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.PLAY_LEVELS) levelsTimerJob?.cancel()
        if (screen != AppScreen.PLAY_MATCH_LOCAL_DUEL) duelTimerJob?.cancel()
        _currentScreen.value = screen
    }

    // --- SETTINGS ---
    fun updateLanguage(code: String) {
        viewModelScope.launch {
            val updated = settings.value.copy(languageCode = code)
            localStore.saveSettings(updated)
            if (_isGoogleSignedIn.value) {
                repository.updatePrivateSettings(updated.languageCode, updated.countryCode, updated.soundEnabled, updated.hapticsEnabled)
            }
        }
    }

    fun updateCountry(countryCode: String) {
        viewModelScope.launch {
            val updated = settings.value.copy(countryCode = countryCode.uppercase())
            localStore.saveSettings(updated)
            _activeProfile.value?.let { persistProfileUpdate(it.copy(countryCode = updated.countryCode)) }
            if (_isGoogleSignedIn.value) {
                repository.updatePrivateSettings(updated.languageCode, updated.countryCode, updated.soundEnabled, updated.hapticsEnabled)
            }
        }
    }

    fun updateSound(enabled: Boolean) {
        viewModelScope.launch { localStore.saveSettings(settings.value.copy(soundEnabled = enabled)) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { localStore.saveSettings(settings.value.copy(hapticsEnabled = enabled)) }
    }

    fun updateDarkTheme(enabled: Boolean) {
        viewModelScope.launch { localStore.saveSettings(settings.value.copy(darkTheme = enabled)) }
    }

    fun updateSensitivity(sens: Float) {
        viewModelScope.launch { localStore.saveSettings(settings.value.copy(swipeSensitivity = sens.coerceIn(0.5f, 2.0f))) }
    }

    // --- ARROW MAZE LEVELS MODE ---
    fun startLevelsMode() {
        val profile = _activeProfile.value ?: return
        stopAllGameLoops()
        val startLvl = profile.level.coerceAtLeast(1L)
        loadMazeForLevel(startLvl, resetScore = true)
        _currentScreen.value = AppScreen.PLAY_LEVELS
        startLevelsTimer()
    }

    private fun loadMazeForLevel(
        lvl: Long,
        resetScore: Boolean,
        preserveTimer: Boolean = false,
        overrideTimerSec: Int? = null
    ) {
        val forced = _levelsState.value.forcedRarity
        val diff = ArrowMazeGenerator.difficultyForLevel(lvl)
        val board = ArrowMazeGenerator.generateSolvableMaze(
            level = lvl,
            difficulty = diff,
            forcedRarity = forced,
            activeEvent = _activeEvent.value
        )
        val timeBudget = ArrowMazeGenerator.computeTimeBudgetSeconds(lvl, diff, board.arrows.size)
        val resolvedTimer = when {
            preserveTimer -> _levelsState.value.levelTimeRemainingSec
            overrideTimerSec != null -> overrideTimerSec
            else -> timeBudget
        }
        val resolvedMax = when {
            preserveTimer -> _levelsState.value.levelTimeMaxSec
            else -> maxOf(timeBudget, resolvedTimer)
        }
        _levelsState.update { prev ->
            LevelsGameState(
                isPlaying = true,
                isPaused = false,
                isGameOver = false,
                currentLevel = lvl,
                difficulty = diff,
                board = board,
                slidingArrow = null,
                blockedArrowId = null,
                score = if (resetScore) 0L else prev.score,
                combo = if (resetScore) 0 else prev.combo,
                bestRunCombo = if (resetScore) 0 else prev.bestRunCombo,
                lives = if (resetScore || !preserveTimer) 3 else prev.lives,
                earnedMoney = if (resetScore) 0L else prev.earnedMoney,
                speedLabel = String.format("%.1fx", 1.0 + (lvl - 1) * 0.15),
                levelTimeRemainingSec = resolvedTimer,
                levelTimeMaxSec = resolvedMax,
                lastFeedback = if (preserveTimer) "BOARD RESET (TIMER KEPT)" else null,
                forcedRarity = null,
                completedLevelPopup = null
            )
        }
        // Check if board generated any rare arrows (e.g. Gold arrow spotted -> Auto give Gold badge!)
        board.arrows.map { it.rarity }.distinct().forEach { rarity ->
            if (rarity != ArrowRarity.STANDARD) {
                checkAutoBadgesOnArrowSeen(rarity, lvl)
            }
        }
    }

    private fun startLevelsTimer() {
        levelsTimerJob?.cancel()
        levelsTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _levelsState.value
                if (!st.isPlaying || st.isGameOver) break
                if (st.isPaused || st.completedLevelPopup != null) continue
                val nextSec = st.levelTimeRemainingSec - 1
                if (nextSec <= 0) {
                    val nextLives = st.lives - 1
                    if (nextLives <= 0) {
                        feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
                        _levelsState.update {
                            it.copy(lives = 0, isPlaying = false, isGameOver = true, lastFeedback = "TIME UP!")
                        }
                        break
                    } else {
                        feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
                        _levelsState.update {
                            it.copy(lives = nextLives, levelTimeRemainingSec = 15, combo = 0, lastFeedback = "HURRY! -1 HEART")
                        }
                    }
                } else {
                    _levelsState.update { it.copy(levelTimeRemainingSec = nextSec) }
                }
            }
        }
    }

    fun onMazeArrowTap(arrow: MazeArrow) {
        val st = _levelsState.value
        if (!st.isPlaying || st.isPaused || st.isGameOver || st.completedLevelPopup != null) return

        val blocked = ArrowMazeGenerator.isArrowBlocked(arrow, st.board.arrows)
        if (!blocked) {
            releaseMazeArrow(arrow)
        } else {
            feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
            val nextLives = st.lives - 1
            viewModelScope.launch {
                _levelsState.update {
                    it.copy(
                        lives = nextLives,
                        combo = 0,
                        blockedArrowId = arrow.id,
                        lastFeedback = "BLOCKED!"
                    )
                }
                delay(240L)
                _levelsState.update { it.copy(blockedArrowId = null) }
                if (nextLives <= 0) {
                    _levelsState.update { it.copy(isPlaying = false, isGameOver = true, lastFeedback = "OUT OF HEARTS") }
                    levelsTimerJob?.cancel()
                }
            }
        }
    }

    private fun releaseMazeArrow(arrow: MazeArrow) {
        val st = _levelsState.value
        val isExtreme = st.currentLevel >= 10L
        val moneyGain = if (isExtreme) arrow.rarity.extremeMoney else arrow.rarity.baseMoney
        val nextCombo = st.combo + 1
        val ptsGain = 100L * arrow.rarity.scoreMultiplier * (1 + nextCombo / 5)
        val remaining = st.board.arrows.filterNot { it.id == arrow.id }
        val clearedBoard = remaining.isEmpty()

        if (clearedBoard) {
            feedback.playLevelUp(settings.value.soundEnabled, settings.value.hapticsEnabled)
        } else {
            feedback.playSwipeSuccess(arrow.rarity, settings.value.soundEnabled, settings.value.hapticsEnabled)
        }

        val nextLvl = if (clearedBoard) (st.currentLevel + 1L).coerceAtMost(9999L) else st.currentLevel
        val bonusSec = if (clearedBoard) st.difficulty.levelClearBonusSec else 0
        applyArrowRewardsToProfile(
            rarity = arrow.rarity,
            moneyGain = moneyGain,
            newLevel = nextLvl,
            runScore = st.score + ptsGain,
            runBestCombo = max(st.bestRunCombo, nextCombo)
        )
        checkAutoBadgesOnArrowSeen(arrow.rarity, nextLvl)

        viewModelScope.launch {
            _levelsState.update {
                val boostedRemaining = if (clearedBoard) it.levelTimeRemainingSec + bonusSec else it.levelTimeRemainingSec
                it.copy(
                    slidingArrow = arrow,
                    board = it.board.copy(
                        arrows = remaining,
                        hintedArrowId = if (it.board.hintedArrowId == arrow.id) null else it.board.hintedArrowId
                    ),
                    score = it.score + ptsGain,
                    combo = nextCombo,
                    bestRunCombo = max(it.bestRunCombo, nextCombo),
                    earnedMoney = it.earnedMoney + moneyGain,
                    levelTimeRemainingSec = boostedRemaining,
                    levelTimeMaxSec = maxOf(it.levelTimeMaxSec, boostedRemaining),
                    completedLevelPopup = if (clearedBoard) {
                        LevelCompletedPopupState(st.currentLevel, bonusSec, nextLvl)
                    } else null,
                    lastFeedback = if (clearedBoard) {
                        "LEVEL ${st.currentLevel} COMPLETED! +${bonusSec}s"
                    } else if (arrow.rarity != ArrowRarity.STANDARD) {
                        "${arrow.rarity.displayName}! +$moneyGain (${arrow.rarity.scoreMultiplier}x)"
                    } else "+$ptsGain"
                )
            }
            delay(330L)
            _levelsState.update { it.copy(slidingArrow = null) }
            if (clearedBoard) {
                delay(1500L)
                // Automatically ignite Celestial Event on milestones when no event is active
                if (_activeEvent.value == GameEvent.NONE && st.currentLevel % 2L == 0L) {
                    triggerGameEvent(GameEvent.CELESTIAL, durationSec = 75, fromStaff = false)
                }
                val boostedTimer = _levelsState.value.levelTimeRemainingSec
                loadMazeForLevel(
                    lvl = nextLvl,
                    resetScore = false,
                    preserveTimer = false,
                    overrideTimerSec = boostedTimer
                )
            }
        }
    }

    fun useHintPowerUp() {
        val st = _levelsState.value
        if (!st.isPlaying || st.isPaused || st.isGameOver) return
        val prof = _activeProfile.value ?: return
        if (st.board.hintedArrowId != null) {
            _levelsState.update { it.copy(lastFeedback = "HINT ALREADY ACTIVE") }
            return
        }
        val hintCost = 50L
        if (prof.money < hintCost) {
            feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
            _levelsState.update { it.copy(lastFeedback = "NEED $50 FOR HINT") }
            _statusBanner.value = "Need 50 Money for Hint!"
            return
        }
        val hint = ArrowMazeGenerator.findUnblockedArrow(st.board) ?: return
        persistProfileUpdate(prof.copy(money = prof.money - hintCost))
        _levelsState.update { it.copy(board = it.board.copy(hintedArrowId = hint.id), lastFeedback = "HINT (-$50)") }
    }

    fun useMagnetPowerUp() {
        val st = _levelsState.value
        if (!st.isPlaying || st.isPaused || st.isGameOver) return
        val prof = _activeProfile.value ?: return
        val clearCost = 100L
        if (prof.money < clearCost) {
            feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
            _levelsState.update { it.copy(lastFeedback = "NEED $100 FOR CLEAR 1") }
            _statusBanner.value = "Need 100 Money for Clear 1!"
            return
        }
        val freeArrow = ArrowMazeGenerator.findUnblockedArrow(st.board) ?: return
        persistProfileUpdate(prof.copy(money = prof.money - clearCost))
        releaseMazeArrow(freeArrow)
    }

    fun restartCurrentLevel() {
        val st = _levelsState.value
        if (st.isGameOver) return
        val lvl = st.currentLevel.coerceAtLeast(1L)
        // Free reset — strictly preserves the remaining timer so resetting doesn't refill time!
        loadMazeForLevel(lvl, resetScore = false, preserveTimer = true)
    }

    fun toggleLevelsPause() {
        _levelsState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun exitLevelsToHome() {
        levelsTimerJob?.cancel()
        _levelsState.update { it.copy(isPlaying = false, isPaused = false) }
        _currentScreen.value = AppScreen.HOME
    }

    private fun applyArrowRewardsToProfile(
        rarity: ArrowRarity,
        moneyGain: Long,
        newLevel: Long,
        runScore: Long,
        runBestCombo: Int
    ) {
        val profile = _activeProfile.value ?: return
        val extraTier = rarity.currencyAwardTier
        val extraAmt = rarity.currencyAwardAmount
        val updated = profile.copy(
            level = max(profile.level, newLevel),
            money = profile.money + moneyGain,
            diamond = profile.diamond + if (extraTier == CurrencyTier.DIAMOND) extraAmt else 0L,
            rainbow = profile.rainbow + if (extraTier == CurrencyTier.RAINBOW) extraAmt else 0L,
            voidCrystals = profile.voidCrystals + if (extraTier == CurrencyTier.VOID) extraAmt else 0L,
            amethyst = profile.amethyst + if (extraTier == CurrencyTier.AMETHYST) extraAmt else 0L,
            celestial = profile.celestial + if (extraTier == CurrencyTier.CELESTIAL) extraAmt else 0L,
            highScore = max(profile.highScore, runScore),
            bestCombo = max(profile.bestCombo, runBestCombo.toLong()),
            arrowsSwiped = profile.arrowsSwiped + 1L
        )
        persistProfileUpdate(updated)
    }

    private fun checkAutoBadgesOnArrowSeen(rarity: ArrowRarity, currentLevel: Long) {
        val profile = _activeProfile.value ?: return
        val badges = customBadges.value
        val triggerKey = rarity.autoBadgeTriggerKey
        val newlyEarned = mutableListOf<String>()

        badges.forEach { badge ->
            val matchesArrow = triggerKey != "NONE" && badge.autoTrigger.equals(triggerKey, ignoreCase = true)
            val matchesLevel = when (badge.autoTrigger.uppercase()) {
                "LEVEL_10" -> currentLevel >= 10
                "LEVEL_25" -> currentLevel >= 25
                "LEVEL_50" -> currentLevel >= 50
                else -> false
            }
            if ((matchesArrow || matchesLevel) && !profile.badges.contains(badge.name)) {
                newlyEarned.add(badge.name)
            }
        }

        if (newlyEarned.isNotEmpty()) {
            val updated = profile.copy(badges = (profile.badges + newlyEarned).distinct().take(100))
            persistProfileUpdate(updated)
            _statusBanner.value = "Badge Unlocked: ${newlyEarned.joinToString(", ")}"
        }
    }

    // --- MULTI-SCREEN MATCH MODE (2 TO 6 SCREENS, LEVELS 1-9999) ---
    fun setMatchDifficulty(diff: DifficultyTier) { _selectedDifficulty.value = diff }
    fun setMatchLevel(lvl: Long) { _selectedMatchLevel.value = lvl.coerceIn(1L, 9999L) }
    fun setMatchScreenCount(count: Int) { _selectedScreenCount.value = count.coerceIn(2, 6) }

    fun randomizeDifficultyAndLevel() {
        _selectedDifficulty.value = DifficultyTier.entries.random()
        _selectedMatchLevel.value = Random.nextLong(1L, 10_000L)
    }

    fun startLocalMultiScreenDuel(otherPlayerNames: List<String> = listOf("Player 2")) {
        stopAllGameLoops()
        val p1Name = _activeProfile.value?.username ?: "Player 1"
        val count = _selectedScreenCount.value.coerceIn(2, 6)
        val diff = _selectedDifficulty.value
        val lvl = _selectedMatchLevel.value.coerceIn(1L, 9999L)
        val seed = System.nanoTime()
        val sharedBoard = ArrowMazeGenerator.generateSolvableMaze(lvl, diff, seed = seed, activeEvent = _activeEvent.value)
        val matchDuration = ArrowMazeGenerator.computeMatchDurationSeconds(lvl, diff)
        val playersList = buildList {
            add(SplitPlayerState(p1Name, board = sharedBoard))
            for (idx in 2..count) {
                val custom = otherPlayerNames.getOrNull(idx - 2)?.trim().orEmpty()
                add(SplitPlayerState(custom.ifBlank { "Player $idx" }, board = sharedBoard))
            }
        }
        _duelState.value = LocalDuelState(
            difficulty = diff,
            startLevel = lvl,
            screenCount = count,
            isRunning = true,
            isPaused = false,
            isFinished = false,
            timeRemainingSec = matchDuration,
            players = playersList,
            completedLevelPopup = null
        )
        _currentScreen.value = AppScreen.PLAY_MATCH_LOCAL_DUEL
        startDuelLoop()
    }

    private fun startDuelLoop() {
        duelTimerJob?.cancel()
        duelTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _duelState.value
                if (!st.isRunning || st.isFinished) break
                if (st.isPaused || st.completedLevelPopup != null) continue
                val nextSec = st.timeRemainingSec - 1
                if (nextSec <= 0) {
                    finishLocalDuel()
                    break
                } else {
                    _duelState.update { it.copy(timeRemainingSec = nextSec) }
                }
            }
        }
    }

    fun onDuelArrowTap(playerIndex: Int, arrow: MazeArrow) {
        val st = _duelState.value
        if (!st.isRunning || st.isPaused || st.isFinished || st.completedLevelPopup != null) return
        val target = st.players.getOrNull(playerIndex) ?: return
        if (target.clearedCurrentLevel) return
        val blocked = ArrowMazeGenerator.isArrowBlocked(arrow, target.board.arrows)

        if (!blocked) {
            val newCombo = target.combo + 1
            val pts = 100L * arrow.rarity.scoreMultiplier * (1 + newCombo / 4)
            val remaining = target.board.arrows.filterNot { it.id == arrow.id }
            val clearedThisBoard = remaining.isEmpty()

            if (playerIndex == 0) {
                val moneyGain = if (st.difficulty.isExtremeReward) arrow.rarity.extremeMoney else arrow.rarity.baseMoney
                applyArrowRewardsToProfile(arrow.rarity, moneyGain, _activeProfile.value?.level ?: 1L, pts, newCombo)
                checkAutoBadgesOnArrowSeen(arrow.rarity, st.startLevel)
            }
            val updatedPlayer = target.copy(
                board = target.board.copy(arrows = remaining),
                slidingArrow = arrow,
                score = target.score + pts,
                combo = newCombo,
                clearedCurrentLevel = clearedThisBoard
            )
            var allScreensCleared = false
            _duelState.update { cur ->
                val list = cur.players.toMutableList()
                if (playerIndex in list.indices) list[playerIndex] = updatedPlayer
                allScreensCleared = list.isNotEmpty() && list.all { it.clearedCurrentLevel }
                cur.copy(players = list)
            }
            if (allScreensCleared) {
                feedback.playLevelUp(settings.value.soundEnabled, settings.value.hapticsEnabled)
                val nextLvl = (st.startLevel + 1L).coerceAtMost(9999L)
                val bonusSec = st.difficulty.levelClearBonusSec
                _duelState.update { cur ->
                    cur.copy(
                        timeRemainingSec = cur.timeRemainingSec + bonusSec,
                        completedLevelPopup = LevelCompletedPopupState(st.startLevel, bonusSec, nextLvl)
                    )
                }
                viewModelScope.launch {
                    delay(1700L)
                    val nextBoard = ArrowMazeGenerator.generateSolvableMaze(
                        level = nextLvl,
                        difficulty = st.difficulty,
                        seed = System.nanoTime(),
                        activeEvent = _activeEvent.value
                    )
                    _duelState.update { cur ->
                        cur.copy(
                            startLevel = nextLvl,
                            completedLevelPopup = null,
                            players = cur.players.map {
                                it.copy(board = nextBoard, slidingArrow = null, blockedArrowId = null, clearedCurrentLevel = false)
                            }
                        )
                    }
                }
            } else {
                feedback.playSwipeSuccess(arrow.rarity, settings.value.soundEnabled, settings.value.hapticsEnabled)
                viewModelScope.launch {
                    delay(330L)
                    _duelState.update { cur ->
                        val list = cur.players.toMutableList()
                        if (playerIndex in list.indices) list[playerIndex] = list[playerIndex].copy(slidingArrow = null)
                        cur.copy(players = list)
                    }
                }
            }
        } else {
            feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
            viewModelScope.launch {
                _duelState.update { cur ->
                    val list = cur.players.toMutableList()
                    if (playerIndex in list.indices) {
                        list[playerIndex] = list[playerIndex].copy(combo = 0, blockedArrowId = arrow.id)
                    }
                    cur.copy(players = list)
                }
                delay(280L)
                _duelState.update { cur ->
                    val list = cur.players.toMutableList()
                    if (playerIndex in list.indices) list[playerIndex] = list[playerIndex].copy(blockedArrowId = null)
                    cur.copy(players = list)
                }
            }
        }
    }

    private fun finishLocalDuel() {
        val st = _duelState.value
        val maxScore = st.players.maxOfOrNull { it.score } ?: 0L
        val winners = st.players.filter { it.score == maxScore }
        val winner = when {
            winners.size == 1 -> "${winners.first().name} Wins!"
            winners.size > 1 -> "Draw Match!"
            else -> "Match Over"
        }
        val p1 = st.players.firstOrNull()
        if (p1 != null && winners.size == 1 && winners.first().name == p1.name) {
            _activeProfile.value?.let { prof -> persistProfileUpdate(prof.copy(matchWins = prof.matchWins + 1L)) }
        }
        _duelState.update { it.copy(isRunning = false, isFinished = true, winnerText = winner) }
    }

    fun toggleDuelPause() { _duelState.update { it.copy(isPaused = !it.isPaused) } }

    // --- ONLINE MATCH ROOMS (2 TO 6 REAL PLAYERS - GOOGLE/GMAIL OR OWNER/bbuuiilol12) ---
    fun isOwnerPrivileged(): Boolean {
        val prof = _activeProfile.value ?: return false
        val currentUser = Firebase.auth.currentUser
        val isOwnerEmail = currentUser != null &&
            currentUser.isEmailVerified &&
            currentUser.email.equals("hhuutthhjjhhtt@gmail.com", ignoreCase = true)
        return prof.usernameLower == "bbuuiilol12" || prof.playerRole == PlayerRole.OWNER || isOwnerEmail
    }

    fun canAccessMultiplayer(): Boolean = _isGoogleSignedIn.value || isOwnerPrivileged()

    fun createOnlineMatchRoom() {
        val prof = _activeProfile.value
        if (prof == null || !canAccessMultiplayer()) {
            _statusBanner.value = "Sign up with Google or Gmail first to create an Online Multi-Player room!"
            _currentScreen.value = AppScreen.AUTH
            return
        }
        val diff = _selectedDifficulty.value
        val startLvl = _selectedMatchLevel.value.coerceIn(1L, 9999L)
        val maxPlayers = _selectedScreenCount.value.coerceIn(2, 6)
        val seed = Random.nextLong(1000L, 999999L)

        if (!_isGoogleSignedIn.value && isOwnerPrivileged()) {
            onlineRoomJob?.cancel()
            onlineParticipantsJob?.cancel()
            val ownerRoomId = "owner_local_${System.currentTimeMillis()}"
            val baseDuration = ArrowMazeGenerator.computeMatchDurationSeconds(startLvl, diff).toLong()
            val ownerRoom = MatchRoom(
                id = ownerRoomId,
                hostUid = prof.userId,
                hostName = prof.username,
                hostLevel = prof.level.coerceIn(1L, 999_999L),
                hostRole = PlayerRole.OWNER.name,
                hostBadges = PlayerRole.withRoleBadge(PlayerRole.OWNER, prof.badges),
                memberUids = listOf(prof.userId),
                maxPlayers = maxPlayers.toLong(),
                difficulty = diff.name,
                startLevel = startLvl,
                currentLevel = startLvl,
                durationSec = baseDuration,
                bonusSecondsTotal = 0L,
                startedAtMillis = 0L,
                activeEvent = _activeEvent.value.name,
                status = "WAITING",
                seed = seed
            )
            val ownerParticipant = MatchParticipant(
                id = prof.userId,
                userId = prof.userId,
                username = prof.username,
                level = prof.level.coerceIn(1L, 999_999L),
                role = PlayerRole.OWNER.name,
                badges = PlayerRole.withRoleBadge(PlayerRole.OWNER, prof.badges),
                score = 0L,
                removedIds = emptyList(),
                clearedBoard = false
            )
            _activeOnlineRoom.value = ownerRoom
            _activeOnlineParticipants.value = listOf(ownerParticipant)
            _currentScreen.value = AppScreen.PLAY_MATCH_ONLINE_ARENA
            _statusBanner.value = "Owner Multi-Player Room Ready for ${prof.username}!"
            return
        }

        viewModelScope.launch {
            val res = repository.createMatchRoom(
                hostProfile = prof,
                difficulty = diff,
                startLevel = startLvl,
                seed = seed,
                maxPlayers = maxPlayers,
                activeEvent = _activeEvent.value
            )
            res.onSuccess { roomId ->
                observeOnlineRoom(roomId)
                _currentScreen.value = AppScreen.PLAY_MATCH_ONLINE_ARENA
            }.onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Could not create room" }
        }
    }

    fun joinOnlineMatchRoom(room: MatchRoom) {
        val prof = _activeProfile.value
        if (prof == null || !canAccessMultiplayer()) {
            _statusBanner.value = "Sign up with Google or Gmail required to join Online Multi-Player!"
            _currentScreen.value = AppScreen.AUTH
            return
        }
        if (!_isGoogleSignedIn.value) {
            _statusBanner.value = "Sign in with Google or Gmail to join cross-device cloud rooms!"
            return
        }
        if (room.hostUid == prof.userId || room.memberUids.contains(prof.userId)) {
            observeOnlineRoom(room.id)
            _currentScreen.value = AppScreen.PLAY_MATCH_ONLINE_ARENA
            if (room.status == "WAITING") {
                _statusBanner.value = "Waiting for real players to click Join!"
            }
            return
        }
        viewModelScope.launch {
            val res = repository.joinMatchRoom(room, prof)
            res.onSuccess {
                observeOnlineRoom(room.id)
                _currentScreen.value = AppScreen.PLAY_MATCH_ONLINE_ARENA
            }.onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to join room" }
        }
    }

    fun startOnlineMatchEarly() {
        val room = _activeOnlineRoom.value ?: return
        if (room.id.startsWith("owner_local_")) {
            _activeOnlineRoom.value = room.copy(
                status = "PLAYING",
                startedAtMillis = System.currentTimeMillis()
            )
            return
        }
        viewModelScope.launch {
            val res = repository.startOnlineMatchNow(room)
            res.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Wait for at least 1 real player to join first!"
            }
        }
    }

    fun leaveOnlineMatchRoom() {
        val room = _activeOnlineRoom.value
        val uid = _activeProfile.value?.userId
        onlineRoomJob?.cancel()
        onlineRoomJob = null
        onlineParticipantsJob?.cancel()
        onlineParticipantsJob = null
        _activeOnlineRoom.value = null
        _activeOnlineParticipants.value = emptyList()
        _currentScreen.value = AppScreen.PLAY_MATCH_SETUP
        if (room != null && !room.id.startsWith("owner_local_") && room.status == "WAITING" && room.hostUid == uid) {
            viewModelScope.launch { repository.deleteMatchRoom(room.id) }
        }
    }

    private fun observeOnlineRoom(roomId: String) {
        onlineRoomJob?.cancel()
        onlineParticipantsJob?.cancel()
        onlineRoomJob = viewModelScope.launch {
            repository.observeMatchRoom(roomId)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    _statusBanner.value = fsErr?.message ?: err.message
                }
                .collect { _activeOnlineRoom.value = it }
        }
        onlineParticipantsJob = viewModelScope.launch {
            repository.observeMatchParticipants(roomId)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    _statusBanner.value = fsErr?.message ?: err.message
                }
                .collect { _activeOnlineParticipants.value = it }
        }
    }

    fun playOnlineBlockedFeedback() {
        feedback.playMiss(settings.value.soundEnabled, settings.value.hapticsEnabled)
    }

    fun submitOnlineMatchMove(
        arrow: MazeArrow,
        deltaScore: Long,
        removedArrowIds: List<Long>,
        clearedThisLevel: Boolean = false
    ) {
        val room = _activeOnlineRoom.value ?: return
        val prof = _activeProfile.value ?: return
        val participants = _activeOnlineParticipants.value
        val me = participants.firstOrNull { it.userId == prof.userId }
        val currentScore = me?.score ?: if (room.hostUid == prof.userId) room.hostScore else room.guestScore
        val newScore = currentScore + deltaScore

        val diff = DifficultyTier.fromRaw(room.difficulty)
        val moneyGain = if (diff.isExtremeReward) arrow.rarity.extremeMoney else arrow.rarity.baseMoney

        if (clearedThisLevel) {
            feedback.playLevelUp(settings.value.soundEnabled, settings.value.hapticsEnabled)
        } else {
            feedback.playSwipeSuccess(arrow.rarity, settings.value.soundEnabled, settings.value.hapticsEnabled)
        }

        val activeLvl = room.currentLevel.coerceAtLeast(room.startLevel)
        applyArrowRewardsToProfile(
            rarity = arrow.rarity,
            moneyGain = moneyGain,
            newLevel = prof.level,
            runScore = newScore,
            runBestCombo = 1
        )
        checkAutoBadgesOnArrowSeen(arrow.rarity, activeLvl)

        if (room.id.startsWith("owner_local_")) {
            if (clearedThisLevel) {
                val nextLevel = (activeLvl + 1L).coerceAtMost(9999L)
                val bonusSec = diff.levelClearBonusSec.toLong()
                val nextSeed = room.seed + 7919L
                _activeOnlineParticipants.value = participants.map { p ->
                    if (p.userId == prof.userId) {
                        p.copy(score = newScore, removedIds = emptyList(), lastArrowId = null, clearedBoard = false)
                    } else {
                        p.copy(removedIds = emptyList(), lastArrowId = null, clearedBoard = false)
                    }
                }
                _activeOnlineRoom.value = room.copy(
                    currentLevel = nextLevel,
                    bonusSecondsTotal = room.bonusSecondsTotal + bonusSec,
                    seed = nextSeed,
                    hostScore = newScore,
                    hostRemovedIds = emptyList(),
                    hostLastArrowId = null
                )
            } else {
                _activeOnlineParticipants.value = participants.map { p ->
                    if (p.userId == prof.userId) {
                        p.copy(score = newScore, removedIds = removedArrowIds, lastArrowId = arrow.id.toLong(), clearedBoard = false)
                    } else p
                }
                _activeOnlineRoom.value = room.copy(
                    hostScore = newScore,
                    hostRemovedIds = removedArrowIds,
                    hostLastArrowId = arrow.id.toLong()
                )
            }
            return
        }

        viewModelScope.launch {
            repository.updateMatchMove(
                room = room,
                newScore = newScore,
                removedArrowIds = removedArrowIds,
                lastArrowId = arrow.id.toLong(),
                levelClearedThisMove = clearedThisLevel
            )
        }
    }

    fun onOnlineMatchTimerExpired() {
        val room = _activeOnlineRoom.value ?: return
        if (room.status != "PLAYING") return
        val participants = _activeOnlineParticipants.value
        val prof = _activeProfile.value
        val topScore = participants.maxOfOrNull { it.score } ?: 0L
        if (prof != null) {
            val myScore = participants.firstOrNull { it.userId == prof.userId }?.score ?: 0L
            if (myScore == topScore && topScore > 0L) {
                persistProfileUpdate(prof.copy(matchWins = prof.matchWins + 1L))
            }
        }
        if (room.id.startsWith("owner_local_")) {
            _activeOnlineRoom.value = room.copy(
                status = "FINISHED",
                winnerUid = prof?.userId ?: room.hostUid
            )
            return
        }
        viewModelScope.launch {
            repository.finishOnlineMatchByTimeout(room, participants)
        }
    }

    // --- SHOP, EXCHANGE, DAILY REWARDS, ACHIEVEMENTS ---
    fun buyOrEquipSkin(skinId: String) {
        val prof = _activeProfile.value ?: return
        val skin = SkinCatalog.findById(skinId)
        if (prof.unlockedSkins.contains(skinId)) {
            persistProfileUpdate(prof.copy(equippedSkin = skinId))
            _statusBanner.value = "Equipped ${skin.name}"
            return
        }
        val balance = getCurrencyBalance(prof, skin.costTier)
        if (balance < skin.costAmount) {
            _statusBanner.value = "Need ${skin.costAmount} ${skin.costTier.displayName}"
            return
        }
        val deducted = deductCurrency(prof, skin.costTier, skin.costAmount)
        persistProfileUpdate(deducted.copy(unlockedSkins = (deducted.unlockedSkins + skinId).distinct(), equippedSkin = skinId))
        _statusBanner.value = "Unlocked & Equipped ${skin.name}!"
    }

    fun exchangeCurrency(fromTier: CurrencyTier, toTier: CurrencyTier, amountToSpend: Long) {
        val prof = _activeProfile.value ?: return
        if (fromTier == toTier || amountToSpend <= 0L) return
        val currentFrom = getCurrencyBalance(prof, fromTier)
        if (currentFrom < amountToSpend) {
            _statusBanner.value = "Insufficient ${fromTier.displayName}"
            return
        }
        val totalMoneyValue = amountToSpend * fromTier.moneyValue
        val received = totalMoneyValue / toTier.moneyValue
        if (received <= 0L) {
            _statusBanner.value = "Amount too small to convert into ${toTier.displayName}"
            return
        }
        val exactSpend = if (fromTier.moneyValue < toTier.moneyValue) (received * toTier.moneyValue) / fromTier.moneyValue else amountToSpend
        val afterAdd = addCurrency(deductCurrency(prof, fromTier, exactSpend), toTier, received)
        persistProfileUpdate(afterAdd)
        _statusBanner.value = "Converted $exactSpend ${fromTier.displayName} → $received ${toTier.displayName}"
    }

    fun claimDailyReward() {
        val prof = _activeProfile.value ?: return
        val todayEpochDay = System.currentTimeMillis() / 86_400_000L
        val (lastDay, streak) = _dailyClaimInfo.value
        if (lastDay == todayEpochDay) {
            _statusBanner.value = "Today's daily reward already claimed!"
            return
        }
        val nextStreak = if (lastDay == todayEpochDay - 1L) streak + 1L else 1L
        val reward = DailyRewardCatalog.sevenDayRewards[((nextStreak - 1L) % DailyRewardCatalog.sevenDayRewards.size).toInt()]
        persistProfileUpdate(addCurrency(prof, reward.tier, reward.amount))
        _dailyClaimInfo.value = todayEpochDay to nextStreak
        viewModelScope.launch {
            localStore.saveGuestDailyInfo(todayEpochDay, nextStreak)
            if (_isGoogleSignedIn.value) {
                val s = settings.value
                repository.updatePrivateSettings(s.languageCode, s.countryCode, s.soundEnabled, s.hapticsEnabled, todayEpochDay, nextStreak)
            }
        }
        _statusBanner.value = "Day $nextStreak Claimed: +${reward.amount} ${reward.tier.displayName}!"
    }

    fun claimAchievement(achievementId: String) {
        val prof = _activeProfile.value ?: return
        if (prof.achievements.contains(achievementId)) return
        val def = AchievementCatalog.allAchievements.firstOrNull { it.id == achievementId } ?: return
        if (def.metricSelector(prof.toStats()) < def.targetValue) return
        val updated = addCurrency(prof, def.rewardTier, def.rewardAmount)
            .copy(achievements = (prof.achievements + achievementId).distinct())
        persistProfileUpdate(updated)
        _statusBanner.value = "Achievement Claimed: +${def.rewardAmount} ${def.rewardTier.displayName}!"
    }

    // --- OWNER / CO-OWNER / ADMIN COMMANDS ---
    fun canAccessStaffCommands(): Boolean {
        val prof = _activeProfile.value ?: return false
        val currentUser = Firebase.auth.currentUser
        val isOwnerEmail = currentUser != null &&
            currentUser.isEmailVerified &&
            currentUser.email.equals("hhuutthhjjhhtt@gmail.com", ignoreCase = true)
        return prof.playerRole.isStaff || prof.usernameLower == "bbuuiilol12" || isOwnerEmail
    }

    fun executeSetLevel(target: LeaderboardEntry, newLevel: Long) {
        if (!canAccessStaffCommands()) return
        val safeLvl = newLevel.coerceIn(1L, 999_999L)
        applyAdminUpdate(target.copy(level = safeLvl), mapOf("level" to safeLvl))
        _statusBanner.value = "Set ${target.username}'s level to $safeLvl"
    }

    fun executeSetMoney(target: LeaderboardEntry, newMoney: Long) {
        if (!canAccessStaffCommands()) return
        val safeMoney = newMoney.coerceAtLeast(0L)
        applyAdminUpdate(target.copy(money = safeMoney), mapOf("money" to safeMoney))
        _statusBanner.value = "Set ${target.username}'s money to $safeMoney"
    }

    fun executeSetCurrency(target: LeaderboardEntry, tier: CurrencyTier, amount: Long) {
        if (!canAccessStaffCommands()) return
        val safe = amount.coerceAtLeast(0L)
        val updated = when (tier) {
            CurrencyTier.MONEY -> target.copy(money = safe)
            CurrencyTier.DIAMOND -> target.copy(diamond = safe)
            CurrencyTier.RAINBOW -> target.copy(rainbow = safe)
            CurrencyTier.VOID -> target.copy(voidCrystals = safe)
            CurrencyTier.AMETHYST -> target.copy(amethyst = safe)
            CurrencyTier.CELESTIAL -> target.copy(celestial = safe)
        }
        val key = when (tier) {
            CurrencyTier.MONEY -> "money"
            CurrencyTier.DIAMOND -> "diamond"
            CurrencyTier.RAINBOW -> "rainbow"
            CurrencyTier.VOID -> "voidCrystals"
            CurrencyTier.AMETHYST -> "amethyst"
            CurrencyTier.CELESTIAL -> "celestial"
        }
        applyAdminUpdate(updated, mapOf(key to safe))
        _statusBanner.value = "Set ${target.username}'s ${tier.displayName} to $safe"
    }

    fun executeGrantAllSkins(target: LeaderboardEntry) {
        if (!canAccessStaffCommands()) return
        val allIds = SkinCatalog.allSkins.map { it.id }
        applyAdminUpdate(target.copy(unlockedSkins = allIds), mapOf("unlockedSkins" to allIds))
        _statusBanner.value = "Unlocked all skins for ${target.username}"
    }

    fun executeForceNextRarity(rarity: ArrowRarity) {
        if (!canAccessStaffCommands()) return
        _levelsState.update { it.copy(forcedRarity = rarity) }
        _statusBanner.value = "Next maze will include ${rarity.displayName} arrow!"
    }

    fun executeGrantRole(target: LeaderboardEntry, newRole: PlayerRole) {
        if (!canAccessStaffCommands()) return
        val updatedBadges = PlayerRole.withRoleBadge(newRole, target.badges)
        val updated = target.copy(role = newRole.name, badges = updatedBadges)
        if (target.id == _activeProfile.value?.id) _activeProfile.value = updated
        viewModelScope.launch {
            if (target.accountType == "guest") localStore.upsertGuestProfile(updated)
            if (_isGoogleSignedIn.value && target.accountType == "google") {
                repository.adminGrantRole(target.userId, target.usernameLower, newRole, updatedBadges)
            }
        }
        val badgeNote = newRole.roleBadgeName?.let { " + Badge '$it'" } ?: ""
        _statusBanner.value = "Granted ${newRole.displayName} to ${target.username}$badgeNote"
    }

    fun executeCreateBadge(name: String, description: String, iconKey: String, imageData: String?, autoTrigger: String) {
        if (!canAccessStaffCommands()) return
        val cleanName = name.trim().take(40)
        val cleanDesc = description.trim().ifBlank { "Custom badge" }.take(200)
        if (cleanName.isBlank()) return
        val id = "badge_${cleanName.lowercase().replace(Regex("[^a-z0-9]"), "_")}_${System.currentTimeMillis() % 10000}"
        val badge = CustomBadge(id, cleanName, cleanDesc, iconKey, imageData, autoTrigger, _activeProfile.value?.username ?: "bbuuiilol12", true)
        viewModelScope.launch {
            localStore.saveLocalCustomBadge(badge)
            if (_isGoogleSignedIn.value) repository.adminCreateCustomBadge(badge)
        }
        _statusBanner.value = "Saved badge '$cleanName' (Trigger: $autoTrigger)"
    }

    fun executeGrantBadgeToPlayer(target: LeaderboardEntry, badgeName: String) {
        if (!canAccessStaffCommands()) return
        val updatedBadges = (target.badges + badgeName).distinct().take(100)
        applyAdminUpdate(target.copy(badges = updatedBadges), mapOf("badges" to updatedBadges))
        _statusBanner.value = "Awarded badge '$badgeName' to ${target.username}"
    }

    private fun applyAdminUpdate(updated: LeaderboardEntry, cloudPatch: Map<String, Any>) {
        if (updated.id == _activeProfile.value?.id) _activeProfile.value = updated
        viewModelScope.launch {
            if (updated.accountType == "guest") localStore.upsertGuestProfile(updated)
            if (_isGoogleSignedIn.value && updated.accountType == "google") {
                repository.adminUpdatePlayerStats(updated.id.ifBlank { updated.userId }, cloudPatch)
            }
        }
    }

    private fun persistProfileUpdate(updated: LeaderboardEntry) {
        _activeProfile.value = updated
        viewModelScope.launch {
            if (updated.accountType == "guest") localStore.upsertGuestProfile(updated)
            else if (_isGoogleSignedIn.value) repository.syncPlayerStats(updated)
        }
    }

    private fun getCurrencyBalance(p: LeaderboardEntry, tier: CurrencyTier): Long = when (tier) {
        CurrencyTier.MONEY -> p.money
        CurrencyTier.DIAMOND -> p.diamond
        CurrencyTier.RAINBOW -> p.rainbow
        CurrencyTier.VOID -> p.voidCrystals
        CurrencyTier.AMETHYST -> p.amethyst
        CurrencyTier.CELESTIAL -> p.celestial
    }

    private fun addCurrency(p: LeaderboardEntry, tier: CurrencyTier, amount: Long): LeaderboardEntry = when (tier) {
        CurrencyTier.MONEY -> p.copy(money = p.money + amount)
        CurrencyTier.DIAMOND -> p.copy(diamond = p.diamond + amount)
        CurrencyTier.RAINBOW -> p.copy(rainbow = p.rainbow + amount)
        CurrencyTier.VOID -> p.copy(voidCrystals = p.voidCrystals + amount)
        CurrencyTier.AMETHYST -> p.copy(amethyst = p.amethyst + amount)
        CurrencyTier.CELESTIAL -> p.copy(celestial = p.celestial + amount)
    }

    private fun deductCurrency(p: LeaderboardEntry, tier: CurrencyTier, amount: Long): LeaderboardEntry = when (tier) {
        CurrencyTier.MONEY -> p.copy(money = (p.money - amount).coerceAtLeast(0L))
        CurrencyTier.DIAMOND -> p.copy(diamond = (p.diamond - amount).coerceAtLeast(0L))
        CurrencyTier.RAINBOW -> p.copy(rainbow = (p.rainbow - amount).coerceAtLeast(0L))
        CurrencyTier.VOID -> p.copy(voidCrystals = (p.voidCrystals - amount).coerceAtLeast(0L))
        CurrencyTier.AMETHYST -> p.copy(amethyst = (p.amethyst - amount).coerceAtLeast(0L))
        CurrencyTier.CELESTIAL -> p.copy(celestial = (p.celestial - amount).coerceAtLeast(0L))
    }

    private fun stopAllGameLoops() {
        levelsTimerJob?.cancel()
        duelTimerJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        stopAllGameLoops()
        eventTickerJob?.cancel()
        stopCloudListeners()
        feedback.release()
    }
}
