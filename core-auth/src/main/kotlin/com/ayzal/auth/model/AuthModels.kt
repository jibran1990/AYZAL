package com.ayzal.auth.model

import kotlinx.serialization.Serializable

/**
 * Authentication result from login.
 */
@Serializable
data class AuthResult(
    val success: Boolean,
    val user: AuthUser?,
    val error: String?,
    val authProvider: AuthProvider,
    val token: String?,
    val expiresAt: Long?
)

/**
 * Authenticated user profile.
 */
@Serializable
data class AuthUser(
    val userId: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    val authProvider: AuthProvider,
    val createdAt: Long,
    val lastSignedInAt: Long
)

/**
 * Authentication provider enum.
 */
@Serializable
enum class AuthProvider {
    GOOGLE,
    EMAIL,
    ANONYMOUS
}

/**
 * Login request for email authentication.
 */
@Serializable
data class EmailLoginRequest(
    val email: String,
    val password: String
)

/**
 * Sign up request for email authentication.
 */
@Serializable
data class EmailSignUpRequest(
    val email: String,
    val password: String,
    val displayName: String?
)

/**
 * Password reset request.
 */
@Serializable
data class PasswordResetRequest(
    val email: String
)

/**
 * Authentication state.
 */
enum class AuthState {
    UNAUTHENTICATED,
    AUTHENTICATED,
    AUTHENTICATING,
    ERROR
}

/**
 * Login options for the UI.
 */
data class LoginOption(
    val provider: AuthProvider,
    val label: String,
    val icon: String, // Icon name or resource
    val isEnabled: Boolean = true
)