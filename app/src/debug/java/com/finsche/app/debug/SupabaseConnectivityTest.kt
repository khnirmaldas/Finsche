package com.finsche.app.debug

import android.util.Log
import com.finsche.app.BuildConfig
import com.finsche.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Temporary debug-only connectivity test for Supabase.
 *
 * - Strictly read-only: performs no inserts, updates, or deletes on any table.
 * - Never logs API keys, passwords, or tokens.
 * - Lives in src/debug so it is excluded from release builds.
 */
object SupabaseConnectivityTest {

    private const val TAG = "SupabaseConnTest"
    private const val TIMEOUT_MS = 10_000

    data class EndpointCheck(
        val name: String,
        val succeeded: Boolean,
        val httpCode: Int? = null,
        val detail: String
    )

    data class Report(
        val overallSuccess: Boolean,
        val authHealth: EndpointCheck,
        val restProbe: EndpointCheck,
        val sdkProbe: EndpointCheck? = null
    ) {
        fun summary(): String = buildString {
            appendLine(if (overallSuccess) "Supabase Connectivity: PASSED" else "Supabase Connectivity: FAILED")
            appendLine("• ${authHealth.name}: ${if (authHealth.succeeded) "OK" else "FAIL"} (${authHealth.detail})")
            appendLine("• ${restProbe.name}: ${if (restProbe.succeeded) "OK" else "FAIL"} (${restProbe.detail})")
            sdkProbe?.let {
                appendLine("• ${it.name}: ${if (it.succeeded) "OK" else "FAIL"} (${it.detail})")
            }
        }
    }

    /**
     * Runs read-only checks against Supabase Auth health and PostgREST API.
     * Set [includeSdkProbe] to true to also test [SupabaseClient.client.postgrest].
     */
    suspend fun run(includeSdkProbe: Boolean = true): Report = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val apiKey = BuildConfig.SUPABASE_ANON_KEY.trim()

        if (!baseUrl.startsWith("https://")) {
            val fail = EndpointCheck("Config", false, detail = "SUPABASE_URL missing or not HTTPS")
            return@withContext Report(false, fail, fail).also { Log.w(TAG, it.summary()) }
        }
        if (apiKey.isBlank()) {
            val fail = EndpointCheck("Config", false, detail = "SUPABASE_ANON_KEY is empty")
            return@withContext Report(false, fail, fail).also { Log.w(TAG, it.summary()) }
        }

        val authCheck = httpGetCheck(
            name = "Auth Health",
            url = "$baseUrl/auth/v1/health",
            apiKey = apiKey,
            acceptMissingSchema = false
        )

        val restCheck = httpGetCheck(
            name = "REST API (profiles limit=0)",
            url = "$baseUrl/rest/v1/profiles?select=id&limit=0",
            apiKey = apiKey,
            acceptMissingSchema = true
        )

        val sdkCheck = if (includeSdkProbe) runSdkProbe() else null

        val overall = authCheck.succeeded && restCheck.succeeded && (sdkCheck?.succeeded ?: true)
        Report(
            overallSuccess = overall,
            authHealth = authCheck,
            restProbe = restCheck,
            sdkProbe = sdkCheck
        ).also {
            Log.i(TAG, it.summary())
        }
    }

    private fun httpGetCheck(
        name: String,
        url: String,
        apiKey: String,
        acceptMissingSchema: Boolean
    ): EndpointCheck {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText().take(240) }
                .orEmpty()

            when {
                code in 200..299 -> EndpointCheck(name, true, code, "HTTP $code reachable")
                code == 401 && body.contains("42501") -> EndpointCheck(
                    name,
                    true,
                    code,
                    "HTTP 401 REST API responded; table 'public.profiles' exists and blocks unauthenticated anon reads (42501)"
                )
                code == 401 || code == 403 -> EndpointCheck(
                    name,
                    false,
                    code,
                    "HTTP $code unauthorized (check publishable/anon key)"
                )
                acceptMissingSchema && code == 404 && body.contains("PGRST205") -> EndpointCheck(
                    name,
                    true,
                    code,
                    "HTTP $code REST API responded, but table 'public.profiles' is not created yet (apply 001_initial_schema.sql)"
                )
                else -> EndpointCheck(name, false, code, "HTTP $code unexpected response")
            }
        } catch (e: UnknownHostException) {
            EndpointCheck(name, false, detail = "DNS lookup failed — check network or SUPABASE_URL")
        } catch (e: SocketTimeoutException) {
            EndpointCheck(name, false, detail = "Request timed out after ${TIMEOUT_MS}ms")
        } catch (e: ConnectException) {
            EndpointCheck(name, false, detail = "Unable to connect to Supabase host")
        } catch (e: SSLException) {
            EndpointCheck(name, false, detail = "TLS/SSL handshake failed")
        } catch (e: IOException) {
            EndpointCheck(name, false, detail = "Network I/O error: ${e.javaClass.simpleName}")
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun runSdkProbe(): EndpointCheck {
        return try {
            withTimeout(TIMEOUT_MS.toLong()) {
                SupabaseClient.client.postgrest["profiles"].select {
                    limit(0)
                }
            }
            EndpointCheck("Supabase SDK Postgrest", true, 200, "Read-only select succeeded")
        } catch (e: Exception) {
            val type = e.javaClass.simpleName
            val msg = e.message.orEmpty()
            when {
                msg.contains("PGRST205") -> EndpointCheck(
                    "Supabase SDK Postgrest",
                    true,
                    404,
                    "SDK reached PostgREST, but 'public.profiles' is not created yet (apply 001_initial_schema.sql)"
                )
                msg.contains("42501") -> EndpointCheck(
                    "Supabase SDK Postgrest",
                    true,
                    401,
                    "SDK reached PostgREST; table exists and blocks unauthenticated anon reads (42501)"
                )
                msg.contains("401") || msg.contains("403") -> EndpointCheck(
                    "Supabase SDK Postgrest",
                    false,
                    null,
                    "SDK request rejected as unauthorized ($type)"
                )
                else -> EndpointCheck(
                    "Supabase SDK Postgrest",
                    false,
                    null,
                    "SDK probe failed ($type)"
                )
            }
        }
    }
}
