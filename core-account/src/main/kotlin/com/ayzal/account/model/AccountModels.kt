package com.ayzal.account.model

import kotlinx.serialization.Serializable

/**
 * AYZAL Account model.
 * 
 * Represents a user account in the AYZAL streaming application.
 * Supports authentication across Android phone, Android TV and other devices.
 */
@Serializable
data class AyzalAccount(
    val accountId: String,
    val email: String,
    val displayName: String?,
    val profileImageUrl: String?,
    val isEmailVerified: Boolean,
    val createdAt: Long,
    val lastSignedInAt: Long?,
    val status: AccountStatus,
    val preferredLanguage: String = "en",
    val preferredRegion: String? = null
)

/**
 * Account status enumeration.
 */
enum class AccountStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    DELETED
}

/**
 * User session information.
 * 
 * Represents an active authentication session on a device.
 */
@Serializable
data class UserSession(
    val sessionId: String,
    val accountId: String,
    val deviceId: String,
    val deviceName: String,
    val deviceType: DeviceType,
    val accessToken: String,
    val refreshToken: String?,
    val expiresAt: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val isActive: Boolean
)

/**
 * Device type enumeration.
 */
enum class DeviceType {
    PHONE,
    TV,
    TABLET,
    WEB
}

/**
 * Connected device information.
 * 
 * Represents a device that has signed into the user's account.
 * Used for device management and sign-out functionality.
 */
@Serializable
data class ConnectedDevice(
    val deviceId: String,
    val deviceName: String,
    val deviceType: DeviceType,
    val lastActiveAt: Long,
    val ipAddress: String?,
    val location: String?,
    val isCurrentDevice: Boolean,
    val canSignOut: Boolean
)

/**
 * Authentication result.
 */
@Serializable
data class AuthResult(
    val success: Boolean,
    val account: AyzalAccount?,
    val session: UserSession?,
    val error: String?,
    val errorCode: AuthErrorCode?
)

/**
 * Authentication error codes.
 */
enum class AuthErrorCode {
    INVALID_CREDENTIALS,
    ACCOUNT_NOT_FOUND,
    ACCOUNT_SUSPENDED,
    EMAIL_ALREADY_EXISTS,
    WEAK_PASSWORD,
    NETWORK_ERROR,
    SERVER_ERROR,
    TOKEN_EXPIRED,
    INVALID_TOKEN,
    UNKNOWN
}

/**
 * Registration request.
 */
@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String?,
    val deviceId: String,
    val deviceName: String,
    val deviceType: DeviceType
)

/**
 * Login request.
 */
@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceId: String,
    val deviceName: String,
    val deviceType: DeviceType
)

/**
 * Login response.
 */
@Serializable
data class LoginResponse(
    val account: AyzalAccount,
    val session: UserSession
)

/**
 * Sync status enumeration.
 */
enum class SyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    SYNC_ERROR,
    CONFLICT_DETECTED
}

/**
 * Sync result.
 */
@Serializable
data class SyncResult(
    val success: Boolean,
    val syncedItems: Int,
    val errors: List<String>,
    val lastSyncedAt: Long?,
    val message: String?
)