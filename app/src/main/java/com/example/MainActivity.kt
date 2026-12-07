package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.ArcadeFeedback
import com.example.auth.GoogleAuthHelper
import com.example.data.GameRepository
import com.example.data.LocalGuestStore
import com.example.localization.LanguageRegistry
import com.example.localization.LocalizedStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.GoogleHandlePickerScreen
import com.example.ui.screens.HomeMenuScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LocalMultiScreenDuelScreen
import com.example.ui.screens.MatchSetupScreen
import com.example.ui.screens.OnlineMatchArenaScreen
import com.example.ui.screens.OwnerCommandsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopAndExchangeScreen
import com.example.ui.theme.SwipeArrowTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.SwipeArrowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

import android.content.Intent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwipeArrowAppRoot(initialLink = intent?.dataString)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
fun SwipeArrowAppRoot(initialLink: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SwipeArrowViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                SwipeArrowViewModel(
                    repository = GameRepository(app),
                    localStore = LocalGuestStore(app),
                    feedback = ArcadeFeedback(app)
                )
            }
        }
    )

    DisposableEffect(Unit) {
        val authListener = FirebaseAuth.AuthStateListener { auth ->
            viewModel.onFirebaseUserChanged(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(authListener)
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { viewModel.onFirebaseUserChanged(Firebase.auth.currentUser) },
            onUnauthenticated = {},
            scope = scope
        )
        onDispose {
            Firebase.auth.removeAuthStateListener(authListener)
        }
    }

    LaunchedEffect(initialLink) {
        viewModel.tryCompleteIncomingEmailLink(context, initialLink)
    }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isGoogleSignedIn by viewModel.isGoogleSignedIn.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dailyClaimInfo by viewModel.dailyClaimInfo.collectAsStateWithLifecycle()
    val allPlayers by viewModel.allPlayersDirectory.collectAsStateWithLifecycle()
    val globalLeaderboard by viewModel.realGlobalLeaderboard.collectAsStateWithLifecycle()
    val customBadges by viewModel.customBadges.collectAsStateWithLifecycle()
    val levelsState by viewModel.levelsState.collectAsStateWithLifecycle()
    val duelState by viewModel.duelState.collectAsStateWithLifecycle()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()
    val selectedMatchLevel by viewModel.selectedMatchLevel.collectAsStateWithLifecycle()
    val selectedScreenCount by viewModel.selectedScreenCount.collectAsStateWithLifecycle()
    val openMatchRooms by viewModel.openMatchRooms.collectAsStateWithLifecycle()
    val activeOnlineRoom by viewModel.activeOnlineRoom.collectAsStateWithLifecycle()
    val activeOnlineParticipants by viewModel.activeOnlineParticipants.collectAsStateWithLifecycle()
    val activeEvent by viewModel.activeEvent.collectAsStateWithLifecycle()
    val eventSecondsRemaining by viewModel.eventSecondsRemaining.collectAsStateWithLifecycle()
    val ownerCommandsTab by viewModel.ownerCommandsTab.collectAsStateWithLifecycle()

    val currentLang = remember(settings.languageCode) { LanguageRegistry.findByCode(settings.languageCode) }
    val strings = remember(settings.languageCode) { LocalizedStrings.get(settings.languageCode) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    SwipeArrowTheme(
        darkTheme = settings.darkTheme,
        isRtl = currentLang.isRtl
    ) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val prof = activeProfile
                when (currentScreen) {
                    AppScreen.AUTH -> {
                        AuthScreen(
                            strings = strings,
                            countryCode = settings.countryCode,
                            existingGuests = allPlayers.filter { it.accountType == "guest" },
                            authError = authError,
                            onClearError = viewModel::clearAuthError,
                            onGoogleAuthSuccess = { viewModel.onFirebaseUserChanged(Firebase.auth.currentUser) },
                            onSavePendingEmail = viewModel::savePendingEmailForLink,
                            onPlayAsGuest = { name ->
                                viewModel.enterAsGuest(
                                    rawName = name,
                                    duplicateErrMsg = strings.duplicateNameError,
                                    anotherUserErrMsg = strings.anotherUserError,
                                    invalidErrMsg = strings.invalidNameError
                                )
                            },
                            onSwitchGuest = { usernameLower ->
                                viewModel.switchGuestAccount(usernameLower, strings.anotherUserError)
                            },
                            onOpenLanguageQuickPicker = { viewModel.navigateTo(AppScreen.SETTINGS) }
                        )
                    }

                    AppScreen.GOOGLE_HANDLE_PICKER -> {
                        GoogleHandlePickerScreen(
                            strings = strings,
                            authError = authError,
                            onClearError = viewModel::clearAuthError,
                            onSubmitHandle = { handle ->
                                viewModel.submitGooglePlayerHandle(handle, strings.duplicateNameError, strings.invalidNameError)
                            },
                            onSignOut = {
                                GoogleAuthHelper.signOut(credentialManager, scope) {
                                    viewModel.onFirebaseUserChanged(null)
                                }
                            }
                        )
                    }

                    AppScreen.SETTINGS -> {
                        SettingsScreen(
                            strings = strings,
                            settings = settings,
                            onUpdateLanguage = viewModel::updateLanguage,
                            onUpdateCountry = viewModel::updateCountry,
                            onUpdateSound = viewModel::updateSound,
                            onUpdateHaptics = viewModel::updateHaptics,
                            onUpdateDarkTheme = viewModel::updateDarkTheme,
                            onUpdateSensitivity = viewModel::updateSensitivity,
                            onBack = {
                                if (prof == null) viewModel.navigateTo(AppScreen.AUTH)
                                else viewModel.navigateTo(AppScreen.HOME)
                            }
                        )
                    }

                    AppScreen.HOME -> {
                        if (prof != null) {
                            HomeMenuScreen(
                                strings = strings,
                                profile = prof,
                                activeEvent = activeEvent,
                                eventSecondsRemaining = eventSecondsRemaining,
                                canAccessStaffCommands = viewModel.canAccessStaffCommands(),
                                isGoogleSignedIn = isGoogleSignedIn,
                                dailyClaimInfo = dailyClaimInfo,
                                customBadges = customBadges,
                                onNavigate = viewModel::navigateTo,
                                onOpenOwnerCommands = { viewModel.openOwnerCommands(0) },
                                onOpenStaffEvents = { viewModel.openOwnerCommands(3) },
                                onPlayLevels = viewModel::startLevelsMode,
                                onClaimDailyReward = viewModel::claimDailyReward,
                                onSignOutOrExit = {
                                    if (isGoogleSignedIn) {
                                        GoogleAuthHelper.signOut(credentialManager, scope) {
                                            viewModel.onFirebaseUserChanged(null)
                                        }
                                    } else {
                                        viewModel.logoutGuest()
                                    }
                                }
                            )
                        }
                    }

                    AppScreen.PLAY_LEVELS -> {
                        if (prof != null) {
                            GamePlayScreen(
                                strings = strings,
                                profile = prof,
                                state = levelsState,
                                activeEvent = activeEvent,
                                eventSecondsRemaining = eventSecondsRemaining,
                                canAccessStaffCommands = viewModel.canAccessStaffCommands(),
                                onArrowTap = viewModel::onMazeArrowTap,
                                onHint = viewModel::useHintPowerUp,
                                onMagnet = viewModel::useMagnetPowerUp,
                                onRestartLevel = viewModel::restartCurrentLevel,
                                onTogglePause = viewModel::toggleLevelsPause,
                                onOpenOwnerCommands = { viewModel.openOwnerCommands(0) },
                                onOpenStaffEvents = { viewModel.openOwnerCommands(3) },
                                onPlayAgain = viewModel::startLevelsMode,
                                onExitGame = viewModel::exitLevelsToHome
                            )
                        }
                    }

                    AppScreen.PLAY_MATCH_SETUP -> {
                        MatchSetupScreen(
                            strings = strings,
                            myUserId = prof?.userId.orEmpty(),
                            selectedDifficulty = selectedDifficulty,
                            selectedLevel = selectedMatchLevel,
                            selectedScreenCount = selectedScreenCount,
                            openRooms = openMatchRooms,
                            allPlayers = allPlayers,
                            customBadges = customBadges,
                            isGoogleSignedIn = isGoogleSignedIn,
                            canAccessMultiplayer = viewModel.canAccessMultiplayer(),
                            isOwnerPrivileged = viewModel.isOwnerPrivileged(),
                            onSelectDifficulty = viewModel::setMatchDifficulty,
                            onSelectLevel = viewModel::setMatchLevel,
                            onSelectScreenCount = viewModel::setMatchScreenCount,
                            onRandomize = viewModel::randomizeDifficultyAndLevel,
                            onStartLocalDuel = viewModel::startLocalMultiScreenDuel,
                            onCreateOnlineRoom = viewModel::createOnlineMatchRoom,
                            onJoinOnlineRoom = viewModel::joinOnlineMatchRoom,
                            onRequireSignUp = { viewModel.navigateTo(AppScreen.AUTH) },
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                    }

                    AppScreen.PLAY_MATCH_LOCAL_DUEL -> {
                        if (prof != null) {
                            LocalMultiScreenDuelScreen(
                                strings = strings,
                                profile = prof,
                                duelState = duelState,
                                activeEvent = activeEvent,
                                eventSecondsRemaining = eventSecondsRemaining,
                                canAccessStaffCommands = viewModel.canAccessStaffCommands(),
                                onArrowTapPlayer = viewModel::onDuelArrowTap,
                                onTogglePause = viewModel::toggleDuelPause,
                                onOpenOwnerCommands = { viewModel.openOwnerCommands(0) },
                                onRematch = { viewModel.startLocalMultiScreenDuel(duelState.players.drop(1).map { it.name }) },
                                onExitMatch = { viewModel.navigateTo(AppScreen.HOME) }
                            )
                        }
                    }

                    AppScreen.PLAY_MATCH_ONLINE_ARENA -> {
                        if (prof != null) {
                            OnlineMatchArenaScreen(
                                strings = strings,
                                profile = prof,
                                room = activeOnlineRoom,
                                participants = activeOnlineParticipants,
                                allPlayers = allPlayers,
                                customBadges = customBadges,
                                activeEvent = activeEvent,
                                eventSecondsRemaining = eventSecondsRemaining,
                                isOwnerPrivileged = viewModel.isOwnerPrivileged(),
                                onSubmitMove = viewModel::submitOnlineMatchMove,
                                onBlockedTap = viewModel::playOnlineBlockedFeedback,
                                onStartEarly = viewModel::startOnlineMatchEarly,
                                onTimerExpired = viewModel::onOnlineMatchTimerExpired,
                                onBack = viewModel::leaveOnlineMatchRoom
                            )
                        }
                    }

                    AppScreen.LEADERBOARDS -> {
                        if (prof != null) {
                            LeaderboardScreen(
                                strings = strings,
                                entries = globalLeaderboard,
                                myCountryCode = settings.countryCode,
                                myUserId = prof.userId,
                                onBack = { viewModel.navigateTo(AppScreen.HOME) }
                            )
                        }
                    }

                    AppScreen.SHOP_EXCHANGE -> {
                        if (prof != null) {
                            ShopAndExchangeScreen(
                                strings = strings,
                                profile = prof,
                                onBuyOrEquipSkin = viewModel::buyOrEquipSkin,
                                onExchangeCurrency = viewModel::exchangeCurrency,
                                onClaimAchievement = viewModel::claimAchievement,
                                onBack = { viewModel.navigateTo(AppScreen.HOME) }
                            )
                        }
                    }

                    AppScreen.OWNER_COMMANDS -> {
                        if (prof != null && viewModel.canAccessStaffCommands()) {
                            OwnerCommandsScreen(
                                strings = strings,
                                currentProfile = prof,
                                allPlayers = allPlayers,
                                customBadges = customBadges,
                                activeEvent = activeEvent,
                                eventSecondsRemaining = eventSecondsRemaining,
                                selectedTab = ownerCommandsTab,
                                onSelectTab = viewModel::setOwnerCommandsTab,
                                onSetLevel = viewModel::executeSetLevel,
                                onSetMoney = viewModel::executeSetMoney,
                                onSetCurrency = viewModel::executeSetCurrency,
                                onGrantAllSkins = viewModel::executeGrantAllSkins,
                                onForceNextRarity = viewModel::executeForceNextRarity,
                                onTriggerEvent = { ev, sec -> viewModel.triggerGameEvent(ev, durationSec = sec) },
                                onGrantRole = viewModel::executeGrantRole,
                                onCreateBadge = viewModel::executeCreateBadge,
                                onGrantBadgeToPlayer = viewModel::executeGrantBadgeToPlayer,
                                onBack = { viewModel.navigateTo(AppScreen.HOME) }
                            )
                        }
                    }
                }
            }
        }
    }
}
