package com.finsche.app.data.repository

import android.util.Patterns
import com.finsche.app.BuildConfig
import com.finsche.app.core.security.AuthUnavailableException
import com.finsche.app.core.security.AuthValidationException
import com.finsche.app.core.security.PasswordPolicy
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.core.supabase.SupabaseConfig
import com.finsche.app.core.util.suspendRunCatching
import com.finsche.app.data.local.ProfileDao
import com.finsche.app.data.local.ProfileEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val supabaseClient: SupabaseClient?,
    private val userPreferences: UserPreferences,
    private val profileDao: ProfileDao,
    private val finscheRepository: FinscheRepository
) {
    val isSupabaseConfigured: Boolean get() = supabaseClient != null

    /** Offline LOCAL fallback is strictly forbidden in release builds. */
    val isLocalDevAuthAllowed: Boolean get() = BuildConfig.DEBUG && supabaseClient == null

    suspend fun currentUserId(): String = userPreferences.preferences.first().currentUserId

    suspend fun signInWithEmail(email: String, password: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(AuthValidationException("Enter a valid email address."))
        }
        if (password.isBlank()) {
            return Result.failure(AuthValidationException("Enter your password."))
        }

        val client = supabaseClient
        return if (client != null) {
            suspendRunCatching {
                client.auth.signInWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
                val user = client.auth.currentUserOrNull()
                    ?: throw AuthUnavailableException()
                val name = user.userMetadata?.get("full_name")?.toString()?.trim('"')
                    ?.takeIf { it.isNotBlank() }
                    ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                ensureLocalProfile(user.id, name, cleanEmail, "SUPABASE")
                user.id
            }
        } else if (BuildConfig.DEBUG) {
            // Debug-only offline dev fallback (never reachable in release builds)
            suspendRunCatching {
                val deterministicId = UUID.nameUUIDFromBytes("finsche-dev:$cleanEmail".toByteArray()).toString()
                val existing = profileDao.getProfile(deterministicId)
                val name = existing?.fullName?.takeIf { it.isNotBlank() }
                    ?: cleanEmail.substringBefore("@").replace(".", " ")
                        .split(" ")
                        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                ensureLocalProfile(deterministicId, name, cleanEmail, "LOCAL")
                deterministicId
            }
        } else {
            Result.failure(AuthUnavailableException())
        }
    }

    suspend fun signUpWithEmail(fullName: String, email: String, password: String): Result<String> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            return Result.failure(AuthValidationException("Enter your full name."))
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(AuthValidationException("Enter a valid email address."))
        }
        PasswordPolicy.validateForSignUp(password)?.let { msg ->
            return Result.failure(AuthValidationException(msg))
        }

        val client = supabaseClient
        return if (client != null) {
            suspendRunCatching {
                client.auth.signUpWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
                val user = client.auth.currentUserOrNull()
                    ?: throw AuthUnavailableException(
                        "Account created. Please verify your email address before signing in."
                    )
                ensureLocalProfile(user.id, cleanName, cleanEmail, "SUPABASE")
                user.id
            }
        } else if (BuildConfig.DEBUG) {
            // Debug-only offline dev fallback (never reachable in release builds)
            suspendRunCatching {
                val uid = UUID.nameUUIDFromBytes("finsche-dev:$cleanEmail".toByteArray()).toString()
                ensureLocalProfile(uid, cleanName, cleanEmail, "LOCAL")
                uid
            }
        } else {
            Result.failure(AuthUnavailableException())
        }
    }

    suspend fun signInWithGoogleIdToken(idToken: String, displayName: String?, email: String?): Result<String> {
        if (idToken.isBlank()) {
            return Result.failure(AuthValidationException("Unable to verify Google account. Please try again."))
        }
        val client = supabaseClient
        return if (client != null) {
            suspendRunCatching {
                client.auth.signInWith(IDToken) {
                    this.idToken = idToken
                    this.provider = Google
                }
                val user = client.auth.currentUserOrNull()
                    ?: throw AuthUnavailableException()
                val resolvedEmail = user.email ?: email.orEmpty()
                val resolvedName = displayName?.takeIf { it.isNotBlank() }
                    ?: resolvedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                ensureLocalProfile(user.id, resolvedName, resolvedEmail, "SUPABASE")
                user.id
            }
        } else {
            Result.failure(AuthUnavailableException())
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(AuthValidationException("Enter a valid email address."))
        }
        val client = supabaseClient
        return if (client != null) {
            suspendRunCatching {
                client.auth.resetPasswordForEmail(cleanEmail)
            }
        } else {
            Result.failure(AuthUnavailableException())
        }
    }

    suspend fun refreshSessionIfPossible(): Boolean {
        val client = supabaseClient ?: return BuildConfig.DEBUG
        return suspendRunCatching {
            client.auth.refreshCurrentSession()
            true
        }.getOrDefault(false)
    }

    suspend fun signOut() {
        suspendRunCatching { supabaseClient?.auth?.signOut() }
        userPreferences.clearSession()
    }

    private suspend fun ensureLocalProfile(userId: String, fullName: String, email: String, authMode: String) {
        val existing = profileDao.getProfile(userId)
        if (existing == null) {
            profileDao.upsert(
                ProfileEntity(
                    id = userId,
                    fullName = fullName,
                    email = email,
                    createdAt = Instant.now().toString()
                )
            )
        }
        finscheRepository.seedDefaultCategoriesIfNeeded()
        userPreferences.saveSession(userId, existing?.fullName ?: fullName, email, authMode)
    }

    val isGoogleOAuthAvailable: Boolean get() = SupabaseConfig.isGoogleOAuthConfigured
}
