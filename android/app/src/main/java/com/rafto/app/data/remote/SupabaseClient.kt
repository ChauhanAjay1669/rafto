package com.rafto.app.data.remote

import com.rafto.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AiProposedAction(
    val actionType: String,
    val summary: String,
    val fields: Map<String, String> = emptyMap()
)

@Serializable
data class AiAssistantResponse(
    val reply: String,
    val proposedAction: AiProposedAction? = null,
    val quotaExhausted: Boolean = false
)

@Serializable
data class AiAssistantRequest(
    val message: String,
    val language: String = "hinglish",
    val imageBase64: String? = null,
    val imageMimeType: String? = null,
    val localContextSummary: Map<String, String> = emptyMap()
)

@Serializable
data class AuthResponse(
    val access_token: String = "",
    val user_id: String = "",
    val error: String? = null
)

@Serializable
data class RouteOptimizeRequest(
    val stops: List<List<Double>> // [[lat, lng], ...]
)

@Serializable
data class RouteOptimizeResponse(
    val status: String = "ok",
    val message: String = "",
    val orderedIndices: List<Int> = emptyList()
)

@Serializable
data class GpsPointDto(
    val organization_id: String,
    val trip_id: String,
    val vehicle_id: String,
    val driver_id: String? = null,
    val latitude: Double,
    val longitude: Double,
    val speed_mps: Float = 0f
)

@Singleton
class SupabaseClient @Inject constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    suspend fun callAiAssistant(
        accessToken: String,
        request: AiAssistantRequest
    ): Result<AiAssistantResponse> = withContext(Dispatchers.IO) {
        if (!isConfigured || accessToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Backend AI proxy not configured or offline"))
        }
        runCatching {
            val body = json.encodeToString(request)
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("${BuildConfig.SUPABASE_URL}/functions/v1/ai-assistant")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .post(body)
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IllegalStateException("AI proxy error (${res.code}): $raw")
                }
                json.decodeFromString<AiAssistantResponse>(raw)
            }
        }
    }

    suspend fun deleteAccount(accessToken: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isConfigured || accessToken.isBlank()) {
            return@withContext Result.success(true)
        }
        runCatching {
            val req = Request.Builder()
                .url("${BuildConfig.SUPABASE_URL}/functions/v1/delete-account")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { res ->
                res.isSuccessful
            }
        }
    }

    suspend fun optimizeRoute(
        accessToken: String,
        stops: List<List<Double>>
    ): Result<RouteOptimizeResponse> = withContext(Dispatchers.IO) {
        if (!isConfigured || accessToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Supabase route-optimize proxy not configured"))
        }
        runCatching {
            val body = json.encodeToString(RouteOptimizeRequest(stops))
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("${BuildConfig.SUPABASE_URL}/functions/v1/route-optimize")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .post(body)
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw IllegalStateException("Route optimize error (${res.code}): $raw")
                RouteOptimizeResponse(status = "ok", message = raw.take(160))
            }
        }
    }

    suspend fun pushGpsPoint(accessToken: String, point: GpsPointDto): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isConfigured || accessToken.isBlank()) {
            return@withContext Result.success(false)
        }
        runCatching {
            val body = json.encodeToString(point).toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("${BuildConfig.SUPABASE_URL}/rest/v1/gps_points")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Prefer", "return=minimal")
                .post(body)
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        }
    }
}
