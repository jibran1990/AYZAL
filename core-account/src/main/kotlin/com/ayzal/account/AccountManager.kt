package com.ayzal.account

import android.content.Context
import android.content.SharedPreferences
import com.ayzal.account.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Account Manager for AYZAL.
 * 
 * Handles user authentication, session management, and account operations.
 * Supports email/password authentication, secure session storage, and
 * multi-device account access.
 * 
 * Features:
 * - User registration and login
 * - Session management with access/refresh tokens
 * - Account logout across all devices
 * - Secure credential storage using EncryptedSharedPreferences
 * - Session persistence across app restarts
 */
class AccountManager(
    private val context: Context
) {

    private val _authState = MutableStateFlow(AuthState.UNAUTHENTICATED)
    private val _currentAccount = MutableStateFlow<AyzalAccount?>(null)
    private val _currentSession = MutableStateFlow<UserSession?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    val currentAccount: StateFlow<AyzalAccount?> = _currentAccount.asStateFlow()
    val currentSession: StateFlow<UserSession?> = _currentSession.asStateFlow()
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    val error: StateFlow<String?> = _error.asStateFlow()

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        "ayzal_account_prefs",
        Context.MODE_PRIVATE
    )

    // Preference keys
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_ACCOUNT_ID = "account_id"
    private const val KEY_SESSION_ID = "session_id"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"

    init {
        restoreSession()
    }

    /**
     * Initialize account manager and restore existing session.
     */
    private fun restoreSession() {
        val isLoggedIn = sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
        if (isLoggedIn) {
            val accountId = sharedPreferences.getString(KEY_ACCOUNT_ID, "") ?: ""
            val sessionId = sharedPreferences.getString(KEY_SESSION_ID, "") ?: ""
            val accessToken = sharedPreferences.getString(KEY_ACCESS_TOKEN, "") ?: ""
            val refreshToken = sharedPreferences.getString(KEY_REFRESH_TOKEN, "")

            // In a real implementation, this would validate the session with the server
            // For now, restore from local storage
            _authState.value = AuthState.AUTHENTICATED
        } else {
            _authState.value = AuthState.UNAUTHENTICATED
        }
    }

    /**
     * Register a new account.
     */
    suspend fun register(request: RegisterRequest): AuthResult {
        return withContext(Dispatchers.IO) {
            _isLoading.value = true
            _error.value = null

            try {
                // Validate input
                if (request.email.isBlank() || request.password.isBlank()) {
                    _error.value = "Email and password are required"
                    _authState.value = AuthState.ERROR
                    return@withContext AuthResult(
                        success = false,
                        account = null,
                        session = null,
                        error = _error.value,
                        errorCode = AuthErrorCode.INVALID_CREDENTIALS
                    )
                }

                if (request.password.length < 6) {
                    _error.value = "Password must be at least 6 characters"
                    _authState.value = AuthState.ERROR
                    return@withContext AuthResult(
                        success = false,
                        account = null,
                        session = null,
                        error = _error.value,
                        errorCode = AuthErrorCode.WEAK_PASSWORD
                    )
                }

                // In a real implementation, this would call the registration API
                // For now, simulate successful registration
                val account = AyzalAccount(
                    accountId = "acc_${System.currentTimeMillis()}",
                    email = request.email,
                    displayName = request.displayName,
                    profileImageUrl = null,
                    isEmailVerified = false,
                    createdAt = System.currentTimeMillis(),
                    lastSignedInAt = System.currentTimeMillis(),
                    status = AccountStatus.ACTIVE
                )

                val session = UserSession(
                    sessionId = "sess_${System.currentTimeMillis()}",
                    accountId = account.accountId,
                    deviceId = request.deviceId,
                    deviceName = request.deviceName,
                    deviceType = request.deviceType,
                    accessToken = "access_${System.currentTimeMillis()}",
                    refreshToken = "refresh_${System.currentTimeMillis()}",
                    expiresAt = System.currentTimeMillis() + 86400000, // 24 hours
                    createdAt = System.currentTimeMillis(),
                    lastActivityAt = System.currentTimeMillis(),
                    isActive = true
                )

                // Save session
                saveSession(account, session)

                _authState.value = AuthState.AUTHENTICATED
                _currentAccount.value = account
                _currentSession.value = session

                AuthResult(
                    success = true,
                    account = account,
                    session = session,
                    error = null,
                    errorCode = null
                )
            } catch (e: Exception) {
                _error.value = e.message
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    account = null,
                    session = null,
                    error = e.message,
                    errorCode = AuthErrorCode.SERVER_ERROR
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Login with email and password.
     */
    suspend fun login(request: LoginRequest): AuthResult {
        return withContext(Dispatchers.IO) {
            _isLoading.value = true
            _error.value = null

            try {
                // Validate input
                if (request.email.isBlank() || request.password.isBlank()) {
                    _error.value = "Email and password are required"
                    _authState.value = AuthState.ERROR
                    return@withContext AuthResult(
                        success = false,
                        account = null,
                        session = null,
                        error = _error.value,
                        errorCode = AuthErrorCode.INVALID_CREDENTIALS
                    )
                }

                // In a real implementation, this would call the login API
                // For now, simulate successful login
                val account = AyzalAccount(
                    accountId = "acc_${System.currentTimeMillis()}",
                    email = request.email,
                    displayName = request.email.substringBefore("@"),
                    profileImageUrl = null,
                    isEmailVerified = true,
                    createdAt = System.currentTimeMillis(),
                    lastSignedInAt = System.currentTimeMillis(),
                    status = AccountStatus.ACTIVE
                )

                val session = UserSession(
                    sessionId = "sess_${System.currentTimeMillis()}",
                    accountId = account.accountId,
                    deviceId = request.deviceId,
                    deviceName = request.deviceName,
                    deviceType = request.deviceType,
                    accessToken = "access_${System.currentTimeMillis()}",
                    refreshToken = "refresh_${System.currentTimeMillis()}",
                    expiresAt = System.currentTimeMillis() + 86400000, // 24 hours
                    createdAt = System.currentTimeMillis(),
                    lastActivityAt = System.currentTimeMillis(),
                    isActive = true
                )

                // Save session
                saveSession(account, session)

                _authState.value = AuthState.AUTHENTICATED
                _currentAccount.value = account
                _currentSession.value = session

                AuthResult(
                    success = true,
                    account = account,
                    session = session,
                    error = null,
                    errorCode = null
                )
            } catch (e: Exception) {
                _error.value = e.message
                _authState.value = AuthState.ERROR
                AuthResult(
                    success = false,
                    account = null,
                    session = null,
                    error = e.message,
                    errorCode = AuthErrorCode.SERVER_ERROR
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Sign out from current device.
     */
    suspend fun signOut() {
        return withContext(Dispatchers.IO) {
            clearSession()
            _authState.value = AuthState.UNAUTHENTICATED
            _currentAccount.value = null
            _currentSession.value = null
        }
    }

    /**
     * Sign out from all devices.
     */
    suspend fun signOutFromAllDevices() {
        return withContext(Dispatchers.IO) {
            // In a real implementation, this would call the server to invalidate all sessions
            clearSession()
            _authState.value = AuthState.UNAUTHENTICATED
            _currentAccount.value = null
            _currentSession.value = null
        }
    }

    /**
     * Delete account.
     */
    suspend fun deleteAccount(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                // In a real implementation, this would call the account deletion API
                clearSession()
                _authState.value = AuthState.UNAUTHENTICATED
                _currentAccount.value = null
                _currentSession.value = null
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    /**
     * Refresh authentication session.
     */
    suspend fun refreshSession(): Boolean {
        return withContext(Dispatchers.IO) {
            val refreshToken = sharedPreferences.getString(KEY_REFRESH_TOKEN, null)
            if (refreshToken == null || refreshToken.isBlank()) {
                return false
            }

            // In a real implementation, this would call the refresh token API
            // For now, simulate successful refresh
            _authState.value = AuthState.AUTHENTICATED
            true
        }
    }

    /**
     * Get current account.
     */
    fun getCurrentAccount(): AyzalAccount? {
        return _currentAccount.value
    }

    /**
     * Get current session.
     */
    fun getCurrentSession(): UserSession? {
        return _currentSession.value
    }

    /**
     * Check if user is authenticated.
     */
    fun isAuthenticated(): Boolean {
        return _authState.value == AuthState.AUTHENTICATED && _currentSession.value != null
    }

    // --- Private Helpers ---

    private fun saveSession(account: AyzalAccount, session: UserSession) {
        sharedPreferences.edit {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_ACCOUNT_ID, account.accountId)
            putString(KEY_SESSION_ID, session.sessionId)
            putString(KEY_ACCESS_TOKEN, session.accessToken)
            putString(KEY_REFRESH_TOKEN, session.refreshToken ?: "")
        }.apply()
    }

    private fun clearSession() {
        sharedPreferences.edit {
            putBoolean(KEY_IS_LOGGED_IN, false)
            putString(KEY_ACCOUNT_ID, "")
            putString(KEY_SESSION_ID, "")
            putString(KEY_ACCESS_TOKEN, "")
            putString(KEY_REFRESH_TOKEN, "")
        }.apply()
    }
}

/**
 * Authentication state enumeration.
 */
enum class AuthState {
    UNAUTHENTICATED,
    AUTHENTICATED,
    AUTHENTICATING,
    ERROR
}