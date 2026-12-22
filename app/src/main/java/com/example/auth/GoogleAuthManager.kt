package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data object NoSavedCredential : GoogleSignInOutcome
    data class Failure(val message: String) : GoogleSignInOutcome
}

object GoogleAuthManager {

    fun currentUserOrNull(): FirebaseUser? {
        return runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    }

    private fun resolveWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return ""
        return runCatching { context.getString(resId) }.getOrDefault("").trim()
    }

    /**
     * Attempts silent Credential Manager Google sign-in with previously authorized accounts.
     * Uses only GetGoogleIdOption per CredentialManager request rules.
     */
    suspend fun attemptAutoSignIn(context: Context): GoogleSignInOutcome {
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Failure("Unable to locate active screen for sign-in.")
        val webClientId = resolveWebClientId(context)
        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Failure("Google Web Client ID is missing in configuration.")
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return executeCredentialRequest(activity, request)
    }

    /**
     * Triggers interactive Google Sign-In flow via Jetpack Credential Manager.
     * Uses only GetSignInWithGoogleOption in the request.
     */
    suspend fun signInWithGoogle(context: Context): GoogleSignInOutcome {
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Failure("Unable to locate active screen for sign-in.")
        val webClientId = resolveWebClientId(context)
        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Failure("Google Web Client ID is missing in configuration.")
        }

        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return executeCredentialRequest(activity, request)
    }

    private suspend fun executeCredentialRequest(
        activity: Activity,
        request: GetCredentialRequest
    ): GoogleSignInOutcome {
        return try {
            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = FirebaseAuth.getInstance()
                    .signInWithCredential(firebaseCredential)
                    .await()
                val user = authResult.user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Failure("Google sign-in completed without an active account.")
                }
            } else {
                GoogleSignInOutcome.Failure("Unsupported credential type returned.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.NoSavedCredential
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Failed to parse Google account token.")
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Google Sign-In could not be completed.")
        } catch (e: Exception) {
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }

    /**
     * Safely detaches cloud listeners inside NonCancellable before signing out of FirebaseAuth
     * and clearing Credential Manager state to prevent PERMISSION_DENIED teardown races.
     */
    suspend fun signOut(
        context: Context,
        onCleanupBeforeSignOut: suspend () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            runCatching { onCleanupBeforeSignOut() }
            runCatching { FirebaseAuth.getInstance().signOut() }
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}
