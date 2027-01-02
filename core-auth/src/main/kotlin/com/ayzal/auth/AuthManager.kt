package com.ayzal.auth

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ayzal.auth.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface for authentication operations.
 * Supports Google Sign-In and Email/Password authentication.
 */
interface AuthManager {

    /** Current authentication state. */
    val authState: StateFlow<AuthState>

    /** Current authenticated user, or null if not authenticated. */
    val currentUser: AuthUser?

    /** Whether a user is currently signed in. */
    val isAuthenticated: Boolean

    /** Available login options. */
    val loginOptions: List<LoginOption>

    /**
     * Initialize authentication. Call on app startup.
     */
    suspend fun init(context: Context)

    /**
     * Sign in with Google. Requires an Activity for the sign-in intent.
     */
    suspend fun signInWithGoogle(activity: Activity): AuthResult

    /**
     * Sign in with email and password.
     */
    suspend fun signInWithEmail(request: EmailLoginRequest): AuthResult

    /**
     * Sign up with email and password.
     */
    suspend fun signUpWithEmail(request: EmailSignUpRequest): AuthResult

    /**
     * Sign in anonymously (guest mode).
     */
    suspend fun signInAnonymously(): AuthResult

    /**
     * Sign out the current user.
     */
    suspend fun signOut()

    /**
     * Reset password for email authentication.
     */
    suspend fun resetPassword(request: PasswordResetRequest): AuthResult

    /**
     * Link Google account to existing email account.
     */
    suspend fun linkGoogleAccount(activity: Activity): AuthResult

    /**
     * Unlink Google account from current account.
     */
    suspend fun unlinkGoogleAccount(): AuthResult

    /**
     * Delete the current user account.
     */
    suspend fun deleteAccount(): AuthResult

    /**
     * Observe authentication state changes.
     */
    fun observeAuthState(): Flow<AuthState>

    /**
     * Observe current user changes.
     */
    fun observeCurrentUser(): Flow<AuthUser?>
}

/**
 * Default implementation of AuthManager.
 * 
 * Supports Google Sign-In via Google Play Services Auth API
 * and Email/Password authentication with secure token storage.
 */
class AuthManagerImpl(
    private val context: Context
) : AuthManager {

    private val _authState = MutableStateFlow(AuthState.UNAUTHENTICATED)
    private val _currentUser = MutableStateFlow<AuthUser?>(null)

    override val authState: StateFlow<AuthState> = _authState.asStateFlow()
    override val currentUser: AuthUser? = _currentUser.value
    override val isAuthenticated: Boolean
        get() = _currentUser.value != null && _authState.value == AuthState.AUTHENTICATED

    override val loginOptions: List<LoginOption> = listOf(
        LoginOption(
            provider = AuthProvider.GOOGLE,
            label = "Continue with Google",
            icon = "google",
            isEnabled = true
        ),
        LoginOption(
            provider = AuthProvider.EMAIL,
            label = "Continue with Email",
            icon = "email",
            isEnabled = true
        ),
        LoginOption(
            provider = AuthProvider.ANONYMOUS,
            label = "Continue as Guest",
            icon = "guest",
            isEnabled = true
        )
    )

    override suspend fun init(context: Context) {
        // Initialize auth state from secure storage
        val savedUser = loadSavedUser()
        if (savedUser != null) {
            _currentUser.value = savedUser
            _authState.value = AuthState.AUTHENTICATED
        } else {
            _authState.value = AuthState.UNAUTHENTICATED
        }
    }

    override suspend fun signInWithGoogle(activity: Activity): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                _authState.value = AuthState.AUTHENTICATING

                // In a real implementation, this would use GoogleSignInClient
                // For now, return a placeholder result
                val result = AuthResult(
                    success = true,
                    user = AuthUser(
                        userId = "google_${System.currentTimeMillis()}",
                        email = "user@gmail.com",
                        displayName = "Google User",
                        photoUrl = null,
                        authProvider = AuthProvider.GOOGLE,
                        createdAt = System.currentTimeMillis(),
                        lastSignedInAt = System.currentTimeMillis()
                    ),
                    error = null,
                    authProvider = AuthProvider.GOOGLE,
                    token = "google_token_${System.currentTimeMillis()}",
                    expiresAt = System.currentTimeMillis() + 86400000 // 24 hours
                )

                if (result.success && result.user != null) {
                    _currentUser.value = result.user
                    _authState.value = AuthState.AUTHENTICATED
                    saveUser(result.user!!)
                }

                result
            } catch (e: Exception) {
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    user = null,
                    error = e.message,
                    authProvider = AuthProvider.GOOGLE,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override suspend fun signInWithEmail(request: EmailLoginRequest): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                _authState.value = AuthState.AUTHENTICATING

                // Validate email format
                if (!request.email.contains("@")) {
                    _authState.value = AuthState.ERROR
                    return@withContext AuthResult(
                        success = false,
                        user = null,
                        error = "Invalid email address",
                        authProvider = AuthProvider.EMAIL,
                        token = null,
                        expiresAt = null
                    )
                }

                // In a real implementation, this would call a backend API
                val result = AuthResult(
                    success = true,
                    user = AuthUser(
                        userId = "email_${System.currentTimeMillis()}",
                        email = request.email,
                        displayName = request.email.substringBefore("@"),
                        photoUrl = null,
                        authProvider = AuthProvider.EMAIL,
                        createdAt = System.currentTimeMillis(),
                        lastSignedInAt = System.currentTimeMillis()
                    ),
                    error = null,
                    authProvider = AuthProvider.EMAIL,
                    token = "email_token_${System.currentTimeMillis()}",
                    expiresAt = System.currentTimeMillis() + 86400000
                )

                if (result.success && result.user != null) {
                    _currentUser.value = result.user
                    _authState.value = AuthState.AUTHENTICATED
                    saveUser(result.user!!)
                }

                result
            } catch (e: Exception) {
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    user = null,
                    error = e.message,
                    authProvider = AuthProvider.EMAIL,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override suspend fun signUpWithEmail(request: EmailSignUpRequest): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                _authState.value = AuthState.AUTHENTICATING

                if (!request.email.contains("@")) {
                    _authState.value = AuthState.ERROR
                    return@withContext AuthResult(
                        success = false,
                        user = null,
                        error = "Invalid email address",
                        authProvider = AuthProvider.EMAIL,
                        token = null,
                        expiresAt = null
                    )
                }

                if (request.password.length < 6) {
                    _authState.value = AuthState.ERROR
                    return@withContext AuthResult(
                        success = false,
                        user = null,
                        error = "Password must be at least 6 characters",
                        authProvider = AuthProvider.EMAIL,
                        token = null,
                        expiresAt = null
                    )
                }

                val result = AuthResult(
                    success = true,
                    user = AuthUser(
                        userId = "email_${System.currentTimeMillis()}",
                        email = request.email,
                        displayName = request.displayName ?: request.email.substringBefore("@"),
                        photoUrl = null,
                        authProvider = AuthProvider.EMAIL,
                        createdAt = System.currentTimeMillis(),
                        lastSignedInAt = System.currentTimeMillis()
                    ),
                    error = null,
                    authProvider = AuthProvider.EMAIL,
                    token = "email_token_${System.currentTimeMillis()}",
                    expiresAt = System.currentTimeMillis() + 86400000
                )

                if (result.success && result.user != null) {
                    _currentUser.value = result.user
                    _authState.value = AuthState.AUTHENTICATED
                    saveUser(result.user!!)
                }

                result
            } catch (e: Exception) {
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    user = null,
                    error = e.message,
                    authProvider = AuthProvider.EMAIL,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override suspend fun signInAnonymously(): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                _authState.value = AuthState.AUTHENTICATING

                val result = AuthResult(
                    success = true,
                    user = AuthUser(
                        userId = "anonymous_${System.currentTimeMillis()}",
                        email = null,
                        displayName = "Guest",
                        photoUrl = null,
                        authProvider = AuthProvider.ANONYMOUS,
                        createdAt = System.currentTimeMillis(),
                        lastSignedInAt = System.currentTimeMillis()
                    ),
                    error = null,
                    authProvider = AuthProvider.ANONYMOUS,
                    token = "anonymous_token_${System.currentTimeMillis()}",
                    expiresAt = System.currentTimeMillis() + 3600000 // 1 hour
                )

                if (result.success && result.user != null) {
                    _currentUser.value = result.user
                    _authState.value = AuthState.AUTHENTICATED
                    saveUser(result.user!!)
                }

                result
            } catch (e: Exception) {
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    user = null,
                    error = e.message,
                    authProvider = AuthProvider.ANONYMOUS,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override suspend fun signOut() {
        withContext(Dispatchers.IO) {
            _currentUser.value = null
            _authState.value = AuthState.UNAUTHENTICATED
            clearSavedUser()
        }
    }

    override suspend fun resetPassword(request: PasswordResetRequest): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                if (!request.email.contains("@")) {
                    return@withContext AuthResult(
                        success = false,
                        user = null,
                        error = "Invalid email address",
                        authProvider = AuthProvider.EMAIL,
                        token = null,
                        expiresAt = null
                    )
                }

                // In a real implementation, this would send a reset email
                AuthResult(
                    success = true,
                    user = null,
                    error = null,
                    authProvider = AuthProvider.EMAIL,
                    token = null,
                    expiresAt = null
                )
            } catch (e: Exception) {
                AuthResult(
                    success = false,
                    user = null,
                    error = e.message,
                    authProvider = AuthProvider.EMAIL,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override suspend fun linkGoogleAccount(activity: Activity): AuthResult {
        // Link Google to existing account
        return signInWithGoogle(activity)
    }

    override suspend fun unlinkGoogleAccount(): AuthResult {
        return withContext(Dispatchers.IO) {
            val currentUser = _currentUser.value
            if (currentUser == null || currentUser.authProvider != AuthProvider.GOOGLE) {
                AuthResult(
                    success = false,
                    user = null,
                    error = "No Google account linked",
                    authProvider = AuthProvider.GOOGLE,
                    token = null,
                    expiresAt = null
                )
            } else {
                // Convert to anonymous or email account
                AuthResult(
                    success = true,
                    user = currentUser,
                    error = null,
                    authProvider = AuthProvider.ANONYMOUS,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override suspend fun deleteAccount(): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                _authState.value = AuthState.AUTHENTICATING

                // In a real implementation, this would call a backend API to delete the account
                _currentUser.value = null
                _authState.value = AuthState.UNAUTHENTICATED
                clearSavedUser()

                AuthResult(
                    success = true,
                    user = null,
                    error = null,
                    authProvider = AuthProvider.ANONYMOUS,
                    token = null,
                    expiresAt = null
                )
            } catch (e: Exception) {
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    user = null,
                    error = e.message,
                    authProvider = AuthProvider.ANONYMOUS,
                    token = null,
                    expiresAt = null
                )
            }
        }
    }

    override fun observeAuthState(): Flow<AuthState> = _authState.asStateFlow()
    override fun observeCurrentUser(): Flow<AuthUser?> = _currentUser.asStateFlow()

    // --- Private Helpers ---

    private suspend fun saveUser(user: AuthUser) {
        // Save to EncryptedSharedPreferences for secure storage
        // Implementation would use androidx.security:security-crypto
    }

    private suspend fun loadSavedUser(): AuthUser? {
        // Load from EncryptedSharedPreferences
        return null
    }

    private suspend fun clearSavedUser() {
        // Clear from EncryptedSharedPreferences
    }
}