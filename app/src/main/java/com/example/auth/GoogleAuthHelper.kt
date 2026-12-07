package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

import android.net.Uri
import android.util.Patterns
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuthException

object GoogleAuthHelper {
    private const val TAG = "Auth"
    private const val AUTH_DOMAIN = "gen-lang-client-0454979844.firebaseapp.com"

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        scope.launch {
            try {
                val activity = context as? Activity
                val cred = if (activity != null) {
                    credentialManager.getCredential(activity, request).credential
                } else {
                    credentialManager.getCredential(context, request).credential
                }
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign in failed")
            }
        }
    }

    fun sendGmailSignInCode(
        context: Context,
        rawEmail: String,
        onCodeSent: (String) -> Unit,
        onError: (String) -> Unit,
        scope: CoroutineScope
    ) {
        val email = rawEmail.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            onError("Enter a valid Gmail / email address.")
            return
        }
        val actionCodeSettings = ActionCodeSettings.newBuilder()
            .setUrl("https://$AUTH_DOMAIN/emailSignIn")
            .setHandleCodeInApp(true)
            .setAndroidPackageName(context.packageName, true, null)
            .build()
        scope.launch {
            try {
                Firebase.auth.sendSignInLinkToEmail(email, actionCodeSettings).await()
                onCodeSent(email)
            } catch (e: FirebaseAuthException) {
                Log.w(TAG, "sendSignInLinkToEmail failed: ${e.errorCode}", e)
                val msg = if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") {
                    "Enable 'Email link (passwordless sign-in)' in Firebase Console -> Authentication -> Sign-in method -> Email/Password, or use Sign in with Google above."
                } else {
                    e.localizedMessage ?: "Could not send code to $email"
                }
                onError(msg)
            } catch (e: Exception) {
                Log.w(TAG, "sendSignInLinkToEmail error", e)
                onError(e.localizedMessage ?: "Could not send verification email.")
            }
        }
    }

    fun verifyGmailCodeAndSignIn(
        context: Context,
        rawEmail: String,
        rawCodeOrLink: String,
        onAuthSuccess: () -> Unit,
        onError: (String) -> Unit,
        scope: CoroutineScope
    ) {
        val email = rawEmail.trim()
        val input = rawCodeOrLink.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            onError("Enter your Gmail / email address.")
            return
        }
        if (input.isBlank()) {
            onError("Paste the verification code or sign-in link from your email.")
            return
        }
        val resolvedLink = resolveEmailLink(context, input)
        if (!Firebase.auth.isSignInWithEmailLink(resolvedLink)) {
            onError("Invalid code or link. Paste the code/link sent to your email.")
            return
        }
        scope.launch {
            try {
                Firebase.auth.signInWithEmailLink(email, resolvedLink).await()
                onAuthSuccess()
            } catch (e: FirebaseAuthException) {
                Log.w(TAG, "signInWithEmailLink failed: ${e.errorCode}", e)
                onError(e.localizedMessage ?: "Verification failed. Request a new code and try again.")
            } catch (e: Exception) {
                Log.w(TAG, "signInWithEmailLink error", e)
                onError(e.localizedMessage ?: "Sign in failed.")
            }
        }
    }

    fun resolveEmailLink(context: Context, rawCodeOrLink: String): String {
        val trimmed = rawCodeOrLink.trim()
        if (Firebase.auth.isSignInWithEmailLink(trimmed)) return trimmed
        val extractedOob = try {
            val uri = Uri.parse(trimmed)
            uri.getQueryParameter("oobCode")?.takeIf { it.isNotBlank() } ?: trimmed
        } catch (_: Exception) {
            trimmed
        }
        val apiKey = try {
            context.getString(R.string.google_api_key)
        } catch (_: Exception) {
            ""
        }
        return "https://$AUTH_DOMAIN/__/auth/action?mode=signIn&oobCode=${Uri.encode(extractedOob)}&apiKey=${Uri.encode(apiKey)}"
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
