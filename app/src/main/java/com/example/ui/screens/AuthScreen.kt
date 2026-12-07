package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.GoogleAuthHelper
import com.example.localization.AppStrings
import com.example.localization.CountryRegistry
import com.example.model.ArrowMazeGenerator
import com.example.model.DifficultyTier
import com.example.model.LeaderboardEntry
import com.example.ui.components.ArrowMazeBoardView
import com.example.ui.theme.CoralTitle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVictory
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    strings: AppStrings,
    countryCode: String,
    existingGuests: List<LeaderboardEntry>,
    authError: String?,
    onClearError: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onSavePendingEmail: (String) -> Unit,
    onPlayAsGuest: (String) -> Unit,
    onSwitchGuest: (String) -> Unit,
    onOpenLanguageQuickPicker: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var guestName by remember { mutableStateOf("") }
    var googleLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    // Gmail -> Send Code -> Enter Code -> Sign In (Multi-Player Cloud Account)
    var gmailAddress by remember { mutableStateOf("") }
    var gmailCode by remember { mutableStateOf("") }
    var gmailCodeSent by remember { mutableStateOf(false) }
    var gmailLoading by remember { mutableStateOf(false) }
    var gmailStatusMsg by remember { mutableStateOf<String?>(null) }
    var gmailError by remember { mutableStateOf<String?>(null) }

    val displayError = authError ?: localError
    val previewMaze = remember { ArrowMazeGenerator.generateSolvableMaze(1L, DifficultyTier.EASY, seed = 77L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.clickable { onOpenLanguageQuickPicker() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = strings.languageLabel, modifier = Modifier.size(16.dp))
                        Text("${CountryRegistry.countryCodeToFlag(countryCode)} $countryCode", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.displayLarge,
                color = CoralTitle,
                fontWeight = FontWeight.ExtraBold
            )

            Box(modifier = Modifier.size(140.dp)) {
                ArrowMazeBoardView(
                    board = previewMaze,
                    skinId = "classic_neon",
                    slidingArrow = null,
                    blockedArrowId = null,
                    onArrowTapOrSwipe = {}
                )
            }

            Button(
                onClick = {
                    onClearError()
                    localError = null
                    googleLoading = true
                    GoogleAuthHelper.onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            googleLoading = false
                            onGoogleAuthSuccess()
                        },
                        onAuthError = { msg ->
                            googleLoading = false
                            localError = msg
                        },
                        scope = scope,
                        onAuthCancelled = { googleLoading = false }
                    )
                },
                enabled = !googleLoading && !gmailLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (googleLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                } else {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(strings.signInGoogle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            // Sign In / Sign Up with Gmail Verification Code (Multi-Player Enabled)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = EmeraldVictory)
                        Text(
                            text = "Sign In / Sign Up with Gmail Code",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Enter your Gmail, press Next to receive a code/link in your email, enter it below & press Sign In to unlock Online Multi-Player.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = gmailAddress,
                        onValueChange = {
                            gmailAddress = it
                            gmailError = null
                        },
                        enabled = !gmailCodeSent && !gmailLoading,
                        label = { Text("Gmail address (e.g. you@gmail.com)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("gmail_email_input")
                    )

                    if (!gmailCodeSent) {
                        Button(
                            onClick = {
                                gmailError = null
                                gmailStatusMsg = null
                                gmailLoading = true
                                GoogleAuthHelper.sendGmailSignInCode(
                                    context = context,
                                    rawEmail = gmailAddress,
                                    onCodeSent = { cleanEmail ->
                                        gmailLoading = false
                                        gmailAddress = cleanEmail
                                        gmailCodeSent = true
                                        onSavePendingEmail(cleanEmail)
                                        gmailStatusMsg = "Verification email sent to $cleanEmail! Check Inbox or Spam, paste the code or link below, then tap Sign In."
                                    },
                                    onError = { errMsg ->
                                        gmailLoading = false
                                        gmailError = errMsg
                                    },
                                    scope = scope
                                )
                            },
                            enabled = !gmailLoading && gmailAddress.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gmail_next_button")
                        ) {
                            if (gmailLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Next • Send Code to Gmail", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        gmailStatusMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldVictory,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedTextField(
                            value = gmailCode,
                            onValueChange = {
                                gmailCode = it
                                gmailError = null
                            },
                            enabled = !gmailLoading,
                            label = { Text("Enter email code or sign-in link") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("gmail_code_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    gmailError = null
                                    gmailLoading = true
                                    GoogleAuthHelper.verifyGmailCodeAndSignIn(
                                        context = context,
                                        rawEmail = gmailAddress,
                                        rawCodeOrLink = gmailCode,
                                        onAuthSuccess = {
                                            gmailLoading = false
                                            onGoogleAuthSuccess()
                                        },
                                        onError = { errMsg ->
                                            gmailLoading = false
                                            gmailError = errMsg
                                        },
                                        scope = scope
                                    )
                                },
                                enabled = !gmailLoading && gmailCode.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("gmail_verify_signin_button")
                            ) {
                                if (gmailLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Sign In", fontWeight = FontWeight.Bold)
                                }
                            }
                            TextButton(
                                onClick = {
                                    gmailCodeSent = false
                                    gmailCode = ""
                                    gmailStatusMsg = null
                                    gmailError = null
                                },
                                enabled = !gmailLoading
                            ) {
                                Text("Change")
                            }
                        }
                    }

                    gmailError?.let { err ->
                        Text(
                            text = err,
                            color = DemonCrimson,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("gmail_error_text")
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = guestName,
                        onValueChange = {
                            guestName = it
                            onClearError()
                            localError = null
                        },
                        label = { Text(strings.enterNameHint) },
                        singleLine = true,
                        isError = displayError != null,
                        modifier = Modifier.fillMaxWidth().testTag("guest_name_input")
                    )

                    if (displayError != null) {
                        Text(
                            text = displayError,
                            color = DemonCrimson,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("auth_error_text")
                        )
                    }

                    OutlinedButton(
                        onClick = { onPlayAsGuest(guestName) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("guest_play_button")
                    ) {
                        Text(strings.playAsGuest, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }

                    val visibleGuests = remember(existingGuests) {
                        existingGuests.filter { it.usernameLower != "bbuuiilol12" }
                    }
                    if (visibleGuests.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleGuests.forEach { guest ->
                                AssistChip(
                                    onClick = { onSwitchGuest(guest.usernameLower) },
                                    label = { Text("${CountryRegistry.countryCodeToFlag(guest.countryCode)} ${guest.username} (Lv.${guest.level})") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleHandlePickerScreen(
    strings: AppStrings,
    authError: String?,
    onClearError: () -> Unit,
    onSubmitHandle: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var handle by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Choose Player Name", style = MaterialTheme.typography.headlineMedium, color = CoralTitle, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = handle,
                    onValueChange = {
                        handle = it
                        onClearError()
                    },
                    label = { Text(strings.enterNameHint) },
                    singleLine = true,
                    isError = authError != null,
                    modifier = Modifier.fillMaxWidth().testTag("google_handle_input")
                )
                if (authError != null) {
                    Text(authError, color = DemonCrimson, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { onSubmitHandle(handle) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text(strings.continueBtn, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.signOut)
                }
            }
        }
    }
}
