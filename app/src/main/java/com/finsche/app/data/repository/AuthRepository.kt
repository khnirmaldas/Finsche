package com.finsche.app.data.repository

import android.util.Patterns
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.core.supabase.SupabaseConfig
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

    suspend fun currentUserId(): String = userPreferences.preferences.first().currentUserId

    suspend fun signInWithEmail(email: String, password: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Enter a valid email address"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }

        val client = supabaseClient
        return if (client != null) {
            runCatching {
                client.auth.signInWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
                val user = client.auth.currentUserOrNull()
                    ?: throw IllegalStateException("Authentication succeeded but no user returned")
                val name = user.userMetadata?.get("full_name")?.toString()?.trim('"')
                    ?.takeIf { it.isNotBlank() }
                    ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                ensureLocalProfile(user.id, name, cleanEmail, "SUPABASE")
                user.id
            }
        } else {
            runCatching {
                val deterministicId = UUID.nameUUIDFromBytes("finsche:$cleanEmail".toByteArray()).toString()
                val existing = profileDao.getProfile(deterministicId)
                val name = existing?.fullName?.takeIf { it.isNotBlank() }
                    ?: cleanEmail.substringBefore("@").replace(".", " ")
                        .split(" ")
                        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                ensureLocalProfile(deterministicId, name, cleanEmail, "LOCAL")
                deterministicId
            }
        }
    }

    suspend fun signUpWithEmail(fullName: String, email: String, password: String): Result<String> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Enter your full name"))
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Enter a valid email address"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }

        val client = supabaseClient
        return if (client != null) {
            runCatching {
                client.auth.signUpWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
                val user = client.auth.currentUserOrNull()
                val uid = user?.id ?: UUID.randomUUID().toString()
                ensureLocalProfile(uid, cleanName, cleanEmail, "SUPABASE")
                uid
            }
        } else {
            runCatching {
                val uid = UUID.nameUUIDFromBytes("finsche:$cleanEmail".toByteArray()).toString()
                ensureLocalProfile(uid, cleanName, cleanEmail, "LOCAL")
                uid
            }
        }
    }

    suspend fun signInWithGoogleIdToken(idToken: String, displayName: String?, email: String?): Result<String> {
        val client = supabaseClient
        return if (client != null) {
            runCatching {
                client.auth.signInWith(IDToken) {
                    this.idToken = idToken
                    this.provider = Google
                }
                val user = client.auth.currentUserOrNull()
                    ?: throw IllegalStateException("Google sign-in did not return a Supabase user")
                val resolvedEmail = user.email ?: email.orEmpty()
                val resolvedName = displayName?.takeIf { it.isNotBlank() }
                    ?: resolvedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                ensureLocalProfile(user.id, resolvedName, resolvedEmail, "SUPABASE")
                user.id
            }
        } else {
            Result.failure(
                IllegalStateException(
                    "Google OAuth requires Supabase credentials in local.properties. See supabase/README.md."
                )
            )
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Enter a valid email address"))
        }
        val client = supabaseClient
        return if (client != null) {
            runCatching {
                client.auth.resetPasswordForEmail(cleanEmail)
            }
        } else {
            Result.failure(
                IllegalStateException(
                    "Password reset emails require Supabase Auth configuration in local.properties."
                )
            )
        }
    }

    suspend fun refreshSessionIfPossible(): Boolean {
        val client = supabaseClient ?: return true
        return runCatching {
            client.auth.refreshCurrentSession()
            true
        }.getOrDefault(false)
    }

    suspend fun signOut() {
        runCatching { supabaseClient?.auth?.signOut() }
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
