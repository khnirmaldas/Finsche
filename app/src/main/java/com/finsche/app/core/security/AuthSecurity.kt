package com.finsche.app.core.security

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Typed marker for validation errors whose messages are safe to show verbatim to users. */
class AuthValidationException(message: String) : IllegalArgumentException(message)

/** Typed marker when remote auth service is unavailable (never leaks internal details). */
class AuthUnavailableException(
    message: String = "Authentication service is currently unavailable. Please try again later."
) : IllegalStateException(message)

/**
 * Centralized password policy enforced on account creation.
 * Keep aligned with Supabase Dashboard -> Authentication -> Providers -> Email -> Minimum password length (8).
 */
object PasswordPolicy {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 128

    private val commonWeakPasswords = setOf(
        "password", "password1", "password123", "12345678", "123456789",
        "1234567890", "qwerty123", "qwerty12", "abc12345", "letmein1",
        "welcome1", "finsche1", "finsche123", "admin123"
    )

    /** Returns a friendly validation error message if invalid, or `null` if the password meets policy. */
    fun validateForSignUp(password: String): String? {
        if (password.isBlank()) return "Enter a password."
        if (password.length < MIN_LENGTH) {
            return "Password must be at least $MIN_LENGTH characters."
        }
        if (password.length > MAX_LENGTH) {
            return "Password must be $MAX_LENGTH characters or fewer."
        }
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        if (!hasLetter || !hasDigit) {
            return "Password must include both letters and numbers."
        }
        if (password.lowercase() in commonWeakPasswords) {
            return "Please choose a stronger, less common password."
        }
        return null
    }
}

/**
 * Maps raw SDK, Ktor, HTTP, and Supabase exceptions to safe, user-friendly messages.
 * Prevents leaking endpoint URLs, stack traces, status bodies, or internal configuration details.
 */
object AuthErrorMapper {
    const val GENERIC_AUTH_ERROR = "Unable to complete authentication. Please try again."
    const val NETWORK_ERROR = "Unable to connect. Check your internet connection and try again."
    const val RATE_LIMIT_ERROR = "Too many attempts. Please wait a moment and try again."

    fun toUserMessage(throwable: Throwable): String {
        if (throwable is AuthValidationException || throwable is AuthUnavailableException) {
            return throwable.message ?: GENERIC_AUTH_ERROR
        }
        if (throwable is UnknownHostException ||
            throwable is SocketTimeoutException ||
            throwable is ConnectException ||
            throwable is IOException
        ) {
            return NETWORK_ERROR
        }
        val raw = throwable.message.orEmpty().lowercase()
        return when {
            raw.contains("invalid login") ||
                raw.contains("invalid_credentials") ||
                raw.contains("invalid credentials") ||
                raw.contains("wrong password") ->
                "Invalid email or password. Please try again."

            raw.contains("already registered") ||
                raw.contains("user_already_exists") ||
                raw.contains("email already") ||
                raw.contains("already exists") ->
                "An account with this email already exists. Try signing in instead."

            raw.contains("email not confirmed") ||
                raw.contains("email_not_confirmed") ->
                "Please verify your email address before signing in."

            raw.contains("rate limit") ||
                raw.contains("over_email_send_rate_limit") ||
                raw.contains("over_request_rate_limit") ||
                raw.contains("too many requests") ||
                raw.contains("status code: 429") ||
                raw.contains("429") ->
                RATE_LIMIT_ERROR

            raw.contains("weak_password") ||
                raw.contains("password should be at least") ->
                "Please choose a stronger password (at least ${PasswordPolicy.MIN_LENGTH} characters with letters and numbers)."

            raw.contains("timeout") ||
                raw.contains("unable to resolve host") ||
                raw.contains("failed to connect") ||
                raw.contains("network") ||
                raw.contains("unreachable") ->
                NETWORK_ERROR

            raw.contains("invalid_grant") ||
                raw.contains("expired") ->
                "Your session expired. Please sign in again."

            raw.contains("signups not allowed") ||
                raw.contains("signup_disabled") ->
                "New account registration is currently disabled."

            else -> GENERIC_AUTH_ERROR
        }
    }

    fun isRateLimitError(throwable: Throwable): Boolean {
        val raw = throwable.message.orEmpty().lowercase()
        return raw.contains("rate limit") ||
            raw.contains("over_email_send_rate_limit") ||
            raw.contains("over_request_rate_limit") ||
            raw.contains("too many requests") ||
            raw.contains("429")
    }
}

enum class AuthAction {
    LOGIN,
    SIGNUP,
    PASSWORD_RESET,
    GOOGLE
}

/**
 * Progressive client-side cooldown helper (never permanently locks out legitimate users).
 * NOTE: Client-side throttling is UX/abuse mitigation only — always enforce server-side
 * rate limits and CAPTCHA in Supabase Dashboard -> Authentication.
 */
class AuthThrottle(
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val failureCounts = mutableMapOf<AuthAction, Int>()
    private val blockedUntilMs = mutableMapOf<AuthAction, Long>()

    fun remainingCooldownSeconds(action: AuthAction): Int {
        val until = blockedUntilMs[action] ?: return 0
        val diffMs = until - clockMs()
        if (diffMs <= 0L) return 0
        return ((diffMs + 999L) / 1000L).toInt()
    }

    fun remainingCooldownAnySeconds(): Int =
        AuthAction.entries.maxOfOrNull { remainingCooldownSeconds(it) } ?: 0

    fun recordSuccess(action: AuthAction) {
        failureCounts.remove(action)
        if (action == AuthAction.PASSWORD_RESET) {
            // Keep a minimum 30s resend cooldown after sending a reset email to avoid spam.
            blockedUntilMs[action] = clockMs() + 30_000L
        } else {
            blockedUntilMs.remove(action)
        }
    }

    fun recordFailure(action: AuthAction, isServerRateLimited: Boolean = false): Int {
        val count = (failureCounts[action] ?: 0) + 1
        failureCounts[action] = count
        val seconds = if (isServerRateLimited) {
            60
        } else {
            when {
                action == AuthAction.PASSWORD_RESET -> minOf(60, 15 * count)
                count < 3 -> 0
                count == 3 -> 5
                count == 4 -> 15
                count == 5 -> 30
                else -> 60
            }
        }
        if (seconds > 0) {
            blockedUntilMs[action] = clockMs() + seconds * 1000L
        }
        return seconds
    }
}
