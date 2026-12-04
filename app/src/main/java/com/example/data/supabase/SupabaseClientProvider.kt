package com.example.data.supabase

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.example.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException

data class ConfigValidationResult(
    val isValid: Boolean,
    val normalizedUrl: String,
    val resolvedKey: String,
    val errorSummary: String? = null
)

data class SupabaseErrorDiagnostic(
    val title: String,
    val message: String,
    val isConfigError: Boolean = false
)

data class ConnectionDiagnostic(
    val success: Boolean,
    val summary: String,
    val detail: String,
    val latencyMs: Long = 0L
)

private class ResilientSessionManager(
    private val appContext: Context?,
    private val json: Json
) : SessionManager {
    private val memory = MemorySessionManager()
    private val prefs by lazy {
        appContext?.getSharedPreferences("supabase_auth_session", Context.MODE_PRIVATE)
    }

    override suspend fun saveSession(session: UserSession) {
        memory.saveSession(session)
        runCatching {
            prefs?.edit()?.putString("session_json", json.encodeToString(session))?.apply()
        }
    }

    override suspend fun loadSession(): UserSession? {
        memory.loadSession()?.let { return it }
        val raw = runCatching { prefs?.getString("session_json", null) }.getOrNull() ?: return null
        return runCatching { json.decodeFromString<UserSession>(raw) }.getOrNull()
    }

    override suspend fun deleteSession() {
        memory.deleteSession()
        runCatching {
            prefs?.edit()?.remove("session_json")?.apply()
        }
    }
}

object SupabaseClientProvider {

    internal val tolerantJson: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    @Volatile
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    @Volatile
    private var overrideUrlForTesting: String? = null

    @Volatile
    private var overrideKeyForTesting: String? = null

    @Volatile
    private var overrideClientForTesting: SupabaseClient? = null

    val supabaseUrl: String
        get() = normalizeProjectUrl(overrideUrlForTesting ?: BuildConfig.SUPABASE_URL)

    internal fun normalizeProjectUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        if (trimmed.contains("supabase.com/dashboard", ignoreCase = true)) return trimmed
        val parsed = runCatching { URI(trimmed) }.getOrNull()
        if (parsed != null && !parsed.scheme.isNullOrBlank() && !parsed.authority.isNullOrBlank()) {
            val path = parsed.path.orEmpty()
            val isSupabaseApiPath = path.startsWith("/rest/v1", ignoreCase = true) ||
                path.startsWith("/auth/v1", ignoreCase = true) ||
                path.startsWith("/storage/v1", ignoreCase = true) ||
                path.startsWith("/functions/v1", ignoreCase = true) ||
                path.startsWith("/realtime/v1", ignoreCase = true)
            if (isSupabaseApiPath || (path.isNotBlank() && parsed.host.orEmpty().endsWith(".supabase.co", ignoreCase = true))) {
                return "${parsed.scheme.lowercase()}://${parsed.authority}"
            }
            return trimmed
        }
        return trimmed.replace(Regex("/(rest|auth|storage|functions|realtime)/v1.*$", RegexOption.IGNORE_CASE), "")
            .trimEnd('/')
    }

    val supabaseKey: String
        get() {
            val testKey = overrideKeyForTesting?.trim()
            if (!testKey.isNullOrBlank()) return testKey

            val publishable = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
            if (isRealCredentialValue(publishable, "YOUR_SUPABASE_PUBLISHABLE_KEY")) {
                return publishable
            }
            val anon = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (isRealCredentialValue(anon, "YOUR_SUPABASE_ANON_KEY")) {
                return anon
            }
            return ""
        }

    val isConfigured: Boolean
        get() = validateConfiguration().isValid

    fun validateConfiguration(): ConfigValidationResult {
        val url = supabaseUrl
        val key = supabaseKey

        if (!isRealCredentialValue(url, "YOUR_SUPABASE_URL")) {
            return ConfigValidationResult(
                isValid = false,
                normalizedUrl = url,
                resolvedKey = key,
                errorSummary = "SUPABASE_URL is missing. Add your Project URL (https://<ref>.supabase.co) in AI Studio Secrets."
            )
        }

        if (url.contains("supabase.com/dashboard", ignoreCase = true)) {
            return ConfigValidationResult(
                isValid = false,
                normalizedUrl = url,
                resolvedKey = key,
                errorSummary = "SUPABASE_URL points to the Supabase Dashboard URL. Use the API Project URL (https://<project-ref>.supabase.co)."
            )
        }

        val allowHttpLocalhost = overrideUrlForTesting != null &&
            (url.startsWith("http://127.0.0.1") || url.startsWith("http://localhost"))

        if (!url.startsWith("https://") && !allowHttpLocalhost) {
            return ConfigValidationResult(
                isValid = false,
                normalizedUrl = url,
                resolvedKey = key,
                errorSummary = "SUPABASE_URL must start with https:// (e.g. https://<project-ref>.supabase.co)."
            )
        }

        val parsedHost = runCatching { URI(url).host }.getOrNull()
        if (parsedHost.isNullOrBlank()) {
            return ConfigValidationResult(
                isValid = false,
                normalizedUrl = url,
                resolvedKey = key,
                errorSummary = "SUPABASE_URL is not a valid URL: $url"
            )
        }

        if (key.isBlank()) {
            return ConfigValidationResult(
                isValid = false,
                normalizedUrl = url,
                resolvedKey = key,
                errorSummary = "SUPABASE_PUBLISHABLE_KEY or SUPABASE_ANON_KEY is missing. Configure one in AI Studio Secrets."
            )
        }

        if (key.startsWith("sb_secret_") || key.contains("service_role", ignoreCase = true)) {
            return ConfigValidationResult(
                isValid = false,
                normalizedUrl = url,
                resolvedKey = "",
                errorSummary = "Secret / service_role key cannot be used in the mobile app. Use the public Publishable or Anon key instead."
            )
        }

        return ConfigValidationResult(
            isValid = true,
            normalizedUrl = url,
            resolvedKey = key
        )
    }

    private fun isRealCredentialValue(value: String, placeholder: String): Boolean {
        return value.isNotBlank() &&
            !value.contains(placeholder, ignoreCase = true) &&
            !value.equals("null", ignoreCase = true)
    }

    @Volatile
    private var cachedClient: SupabaseClient? = null

    val client: SupabaseClient?
        get() {
            overrideClientForTesting?.let { return it }
            val validation = validateConfiguration()
            if (!validation.isValid) return null
            cachedClient?.let { return it }
            return synchronized(this) {
                cachedClient ?: createClient(validation.normalizedUrl, validation.resolvedKey).also {
                    cachedClient = it
                }
            }
        }

    private fun createClient(url: String, key: String): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = key
        ) {
            httpEngine = OkHttp.create()
            defaultSerializer = KotlinXSerializer(tolerantJson)
            install(Auth) {
                sessionManager = ResilientSessionManager(appContext, tolerantJson)
                codeVerifierCache = MemoryCodeVerifierCache()
            }
            install(Postgrest)
            install(Storage)
            install(Functions)
        }
    }

    fun diagnoseError(throwable: Throwable): SupabaseErrorDiagnostic {
        val validation = validateConfiguration()
        if (!validation.isValid) {
            return SupabaseErrorDiagnostic(
                title = "Supabase Configuration Required",
                message = validation.errorSummary ?: "Missing Supabase credentials.",
                isConfigError = true
            )
        }

        val rawMsg = buildString {
            var cur: Throwable? = throwable
            var depth = 0
            while (cur != null && depth < 5) {
                if (!cur.message.isNullOrBlank()) {
                    if (isNotEmpty()) append(" | ")
                    append(cur.message)
                }
                cur = cur.cause
                depth++
            }
        }.ifBlank { throwable::class.java.simpleName }

        return when {
            throwable is RestException -> {
                val status = throwable.statusCode
                when {
                    status == 401 || status == 403 || rawMsg.contains("Invalid API key", ignoreCase = true) ->
                        SupabaseErrorDiagnostic(
                            title = "Authentication / API Key Rejected (HTTP $status)",
                            message = "Supabase rejected the Publishable/Anon key or permissions ($rawMsg). Verify SUPABASE_PUBLISHABLE_KEY / SUPABASE_ANON_KEY and run migration 004.",
                            isConfigError = true
                        )
                    rawMsg.contains("PGRST205", ignoreCase = true) ||
                        rawMsg.contains("42P01", ignoreCase = true) ||
                        rawMsg.contains("Could not find the table", ignoreCase = true) ->
                        SupabaseErrorDiagnostic(
                            title = "Database Tables Not Initialized",
                            message = "Required table missing in ${validation.normalizedUrl} ($rawMsg). Run the complete SQL setup script in Supabase SQL Editor and execute: NOTIFY pgrst, 'reload schema';",
                            isConfigError = false
                        )
                    rawMsg.contains("42501", ignoreCase = true) ||
                        rawMsg.contains("permission denied", ignoreCase = true) ->
                        SupabaseErrorDiagnostic(
                            title = "Database Permission / RLS Error",
                            message = "PostgreSQL denied access ($rawMsg). Ensure all GRANT statements and RLS policies from the SQL setup script were executed.",
                            isConfigError = false
                        )
                    else ->
                        SupabaseErrorDiagnostic(
                            title = "Supabase Query Error (HTTP $status)",
                            message = rawMsg,
                            isConfigError = false
                        )
                }
            }
            hasCause<UnknownHostException>(throwable) ||
                hasCause<ConnectException>(throwable) ||
                hasCause<SocketTimeoutException>(throwable) ||
                throwable is HttpRequestException ->
                SupabaseErrorDiagnostic(
                    title = "Network Unreachable",
                    message = "Unable to reach ${validation.normalizedUrl}: $rawMsg",
                    isConfigError = false
                )
            throwable is SerializationException ->
                SupabaseErrorDiagnostic(
                    title = "Schema / Response Decode Error",
                    message = "Unexpected response format from Supabase: $rawMsg",
                    isConfigError = false
                )
            else ->
                SupabaseErrorDiagnostic(
                    title = "Database Connection Error",
                    message = rawMsg,
                    isConfigError = false
                )
        }
    }

    suspend fun testDatabaseConnection(): ConnectionDiagnostic {
        val validation = validateConfiguration()
        if (!validation.isValid) {
            return ConnectionDiagnostic(
                success = false,
                summary = "Configuration Missing or Invalid",
                detail = validation.errorSummary ?: "Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY (or SUPABASE_ANON_KEY)."
            )
        }

        val activeClient = client ?: return ConnectionDiagnostic(
            success = false,
            summary = "Client Initialization Failed",
            detail = "Could not build Supabase client for ${validation.normalizedUrl}."
        )

        val start = System.currentTimeMillis()
        return try {
            activeClient.from("novels")
                .select(Columns.list("id")) {
                    limit(1)
                }
            val elapsed = System.currentTimeMillis() - start
            ConnectionDiagnostic(
                success = true,
                summary = "Connected (${elapsed}ms)",
                detail = "Successfully reached ${validation.normalizedUrl} and queried public.novels.",
                latencyMs = elapsed
            )
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - start
            val diag = diagnoseError(t)
            ConnectionDiagnostic(
                success = false,
                summary = diag.title,
                detail = diag.message,
                latencyMs = elapsed
            )
        }
    }

    private inline fun <reified T : Throwable> hasCause(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur is T) return true
            cur = cur.cause
            depth++
        }
        return false
    }

    @VisibleForTesting
    internal fun installTestOverride(url: String, key: String) {
        overrideUrlForTesting = url
        overrideKeyForTesting = key.trim()
        val validation = validateConfiguration()
        overrideClientForTesting = if (validation.isValid) {
            createClient(validation.normalizedUrl, validation.resolvedKey)
        } else null
        cachedClient = null
    }

    @VisibleForTesting
    internal fun clearTestOverride() {
        overrideUrlForTesting = null
        overrideKeyForTesting = null
        overrideClientForTesting = null
        cachedClient = null
    }
}
