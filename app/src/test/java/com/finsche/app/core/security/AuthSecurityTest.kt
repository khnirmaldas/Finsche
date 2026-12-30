package com.finsche.app.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class AuthSecurityTest {

    @Test
    fun passwordPolicy_enforcesLengthComplexityAndWeakList() {
        assertNotNull(PasswordPolicy.validateForSignUp(""))
        assertNotNull(PasswordPolicy.validateForSignUp("abc123"))     // < 8 chars
        assertNotNull(PasswordPolicy.validateForSignUp("abcdefgh"))   // no digits
        assertNotNull(PasswordPolicy.validateForSignUp("12345678"))   // no letters / weak
        assertNotNull(PasswordPolicy.validateForSignUp("password123")) // common weak
        assertNotNull(PasswordPolicy.validateForSignUp("a".repeat(129) + "1"))
        assertNull(PasswordPolicy.validateForSignUp("Finsche2026!"))
        assertNull(PasswordPolicy.validateForSignUp("Strong9Pass"))
    }

    @Test
    fun authErrorMapper_hidesRawSdkAndInternalDetails() {
        val rawKtor = IllegalStateException("POST https://secret.supabase.co/auth/v1/token failed: 500 Internal Server Error trace=abc")
        assertEquals(AuthErrorMapper.GENERIC_AUTH_ERROR, AuthErrorMapper.toUserMessage(rawKtor))

        val invalidCreds = IllegalStateException("Invalid login credentials (invalid_credentials)")
        assertEquals("Invalid email or password. Please try again.", AuthErrorMapper.toUserMessage(invalidCreds))

        val rateLimit = IllegalStateException("over_email_send_rate_limit status code: 429")
        assertEquals(AuthErrorMapper.RATE_LIMIT_ERROR, AuthErrorMapper.toUserMessage(rateLimit))
        assertTrue(AuthErrorMapper.isRateLimitError(rateLimit))

        assertEquals(AuthErrorMapper.NETWORK_ERROR, AuthErrorMapper.toUserMessage(UnknownHostException("uxnmsab.supabase.co")))
        assertEquals(AuthErrorMapper.NETWORK_ERROR, AuthErrorMapper.toUserMessage(SocketTimeoutException("timeout")))

        val validation = AuthValidationException("Enter a valid email address.")
        assertEquals("Enter a valid email address.", AuthErrorMapper.toUserMessage(validation))
    }

    @Test
    fun authThrottle_appliesProgressiveCooldownAndResetsOnSuccess() {
        var now = 1_000_000L
        val throttle = AuthThrottle(clockMs = { now })

        // First two login failures: no cooldown
        assertEquals(0, throttle.recordFailure(AuthAction.LOGIN))
        assertEquals(0, throttle.recordFailure(AuthAction.LOGIN))
        // 3rd -> 5s, 4th -> 15s, 5th -> 30s, 6th -> 60s (never locks out permanently)
        assertEquals(5, throttle.recordFailure(AuthAction.LOGIN))
        assertEquals(5, throttle.remainingCooldownSeconds(AuthAction.LOGIN))
        now += 5_000L
        assertEquals(0, throttle.remainingCooldownSeconds(AuthAction.LOGIN))
        assertEquals(15, throttle.recordFailure(AuthAction.LOGIN))
        assertEquals(30, throttle.recordFailure(AuthAction.LOGIN))
        assertEquals(60, throttle.recordFailure(AuthAction.LOGIN))
        assertEquals(60, throttle.recordFailure(AuthAction.LOGIN))

        // Success clears login cooldown immediately
        throttle.recordSuccess(AuthAction.LOGIN)
        assertEquals(0, throttle.remainingCooldownSeconds(AuthAction.LOGIN))

        // Password reset enforces 30s resend cooldown even after success
        throttle.recordSuccess(AuthAction.PASSWORD_RESET)
        assertEquals(30, throttle.remainingCooldownSeconds(AuthAction.PASSWORD_RESET))
        now += 31_000L
        assertEquals(0, throttle.remainingCooldownSeconds(AuthAction.PASSWORD_RESET))

        // Server 429 rate-limit immediately applies 60s cooldown
        assertEquals(60, throttle.recordFailure(AuthAction.SIGNUP, isServerRateLimited = true))
    }
}
