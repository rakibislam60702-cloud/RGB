package com.example.auth

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
data class AuthAccountSummary(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String
)

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data class SignedOut(
        val isSigningIn: Boolean = false,
        val errorMessage: String? = null
    ) : AuthUiState
    data class Authenticated(
        val account: AuthAccountSummary
    ) : AuthUiState
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()

    private val _authState = MutableStateFlow<AuthUiState>(
        resolveInitialState(auth?.currentUser)
    )
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private var autoSignInAttempted = false

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _authState.value = if (user != null && !user.isAnonymous) {
            AuthUiState.Authenticated(user.toSummary())
        } else {
            val current = _authState.value
            if (current is AuthUiState.SignedOut) {
                current
            } else {
                AuthUiState.SignedOut()
            }
        }
    }

    init {
        runCatching { auth?.addAuthStateListener(authStateListener) }
    }

    override fun onCleared() {
        runCatching { auth?.removeAuthStateListener(authStateListener) }
        super.onCleared()
    }

    fun attemptAutoSignInIfNeeded(context: Context) {
        val currentUser = auth?.currentUser
        if (autoSignInAttempted || (currentUser != null && !currentUser.isAnonymous)) return
        autoSignInAttempted = true
        viewModelScope.launch {
            val current = _authState.value
            if (current is AuthUiState.Authenticated) return@launch
            _authState.value = AuthUiState.SignedOut(isSigningIn = true)
            when (val outcome = GoogleAuthManager.attemptAutoSignIn(context)) {
                is GoogleSignInOutcome.Success -> {
                    _authState.value = AuthUiState.Authenticated(outcome.user.toSummary())
                }
                is GoogleSignInOutcome.Cancelled,
                is GoogleSignInOutcome.NoSavedCredential -> {
                    _authState.value = AuthUiState.SignedOut(isSigningIn = false, errorMessage = null)
                }
                is GoogleSignInOutcome.Failure -> {
                    _authState.value = AuthUiState.SignedOut(isSigningIn = false, errorMessage = null)
                }
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _authState.value = AuthUiState.SignedOut(isSigningIn = true, errorMessage = null)
            when (val outcome = GoogleAuthManager.signInWithGoogle(context)) {
                is GoogleSignInOutcome.Success -> {
                    _authState.value = AuthUiState.Authenticated(outcome.user.toSummary())
                }
                is GoogleSignInOutcome.Cancelled -> {
                    _authState.value = AuthUiState.SignedOut(
                        isSigningIn = false,
                        errorMessage = null
                    )
                }
                is GoogleSignInOutcome.NoSavedCredential -> {
                    _authState.value = AuthUiState.SignedOut(
                        isSigningIn = false,
                        errorMessage = "No Google account available on this device. Add an account in system settings."
                    )
                }
                is GoogleSignInOutcome.Failure -> {
                    _authState.value = AuthUiState.SignedOut(
                        isSigningIn = false,
                        errorMessage = outcome.message
                    )
                }
            }
        }
    }

    fun signOut(
        context: Context,
        onCleanupBeforeSignOut: suspend () -> Unit = {}
    ) {
        viewModelScope.launch {
            GoogleAuthManager.signOut(
                context = context,
                onCleanupBeforeSignOut = onCleanupBeforeSignOut
            )
            _authState.value = AuthUiState.SignedOut()
        }
    }

    private fun resolveInitialState(user: FirebaseUser?): AuthUiState {
        return if (user != null && !user.isAnonymous) {
            AuthUiState.Authenticated(user.toSummary())
        } else {
            AuthUiState.SignedOut()
        }
    }

    private fun FirebaseUser.toSummary(): AuthAccountSummary {
        return AuthAccountSummary(
            uid = uid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: "Zara Keyboard User",
            email = email.orEmpty(),
            photoUrl = photoUrl?.toString().orEmpty()
        )
    }
}
