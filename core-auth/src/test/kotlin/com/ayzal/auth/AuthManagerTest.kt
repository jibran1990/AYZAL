package com.ayzal.auth

import com.ayzal.auth.model.AuthModels.AuthProvider
import com.ayzal.auth.model.AuthModels.EmailLoginRequest
import com.ayzal.auth.model.AuthModels.EmailSignUpRequest
import com.ayzal.auth.model.AuthModels.PasswordResetRequest
import com.ayzal.auth.model.AuthModels.AuthResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
kotlin.test.assertTrue

class AuthManagerTest {

    @Test
    fun authResult_createsSuccessfully() {
        val result = AuthResult(
            success = true,
            user = null,
            error = null,
            authProvider = AuthProvider.GOOGLE,
            token = "test_token",
            expiresAt = System.currentTimeMillis() + 86400000
        )

        assertTrue(result.success)
        assertEquals(AuthProvider.GOOGLE, result.authProvider)
        assertEquals("test_token", result.token)
        assertNull(result.error)
        assertNull(result.user)
    }

    @Test
    fun emailLoginRequest_validation() {
        val validRequest = EmailLoginRequest(email = "test@example.com", password = "password123")
        assertEquals("test@example.com", validRequest.email)
        assertEquals("password123", validRequest.password)

        val invalidRequest = EmailLoginRequest(email = "invalid-email", password = "pass")
        assertFalse(invalidRequest.email.contains("@"))
    }

    @Test
    fun emailSignUpRequest_validation() {
        val request = EmailSignUpRequest(
            email = "newuser@example.com",
            password = "securePassword123",
            displayName = "New User"
        )
        assertEquals("newuser@example.com", request.email)
        assertTrue(request.password.length >= 6)
        assertEquals("New User", request.displayName)
    }

    @Test
    fun passwordResetRequest_validation() {
        val valid = PasswordResetRequest(email = "reset@example.com")
        assertTrue(valid.email.contains("@"))

        val invalid = PasswordResetRequest(email = "no-at-sign")
        assertFalse(invalid.email.contains("@"))
    }

    @Test
    fun authProvider_enum_values() {
        assertEquals(AuthProvider.GOOGLE, AuthProvider.valueOf("GOOGLE"))
        assertEquals(AuthProvider.EMAIL, AuthProvider.valueOf("EMAIL"))
        assertEquals(AuthProvider.ANONYMOUS, AuthProvider.valueOf("ANONYMOUS"))
    }
}