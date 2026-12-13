package com.example.data.network

import android.util.Base64
import com.example.data.local.ApiEnvironmentEntity
import com.example.data.model.ApiResponseResult
import com.example.data.model.AuthType
import com.example.data.model.HttpMethod
import com.example.data.model.JsonFormatter
import com.example.data.model.KeyValuePair
import com.example.data.model.KeyValueSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class ApiExecutor {
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun execute(
        environment: ApiEnvironmentEntity?,
        method: HttpMethod,
        rawPathOrUrl: String,
        queryParams: List<KeyValuePair>,
        endpointHeaders: List<KeyValuePair>,
        bodyText: String,
        overrideAuthType: AuthType? = null,
        overrideAuthToken: String? = null,
        overrideApiKeyHeader: String? = null
    ): ApiResponseResult = withContext(Dispatchers.IO) {
        val resolvedUrl = buildResolvedUrl(environment?.baseUrl.orEmpty(), rawPathOrUrl, queryParams)
        if (resolvedUrl == null) {
            return@withContext ApiResponseResult(
                isSuccess = false,
                statusCode = null,
                statusMessage = "URL 无效",
                resolvedUrl = rawPathOrUrl.ifBlank { "(未填写地址)" },
                latencyMs = 0L,
                responseSizeBytes = 0L,
                responseHeaders = emptyMap(),
                responseBody = "",
                errorMessage = "请先配置有效的 Base URL 或在路径中输入完整的 http(s):// 地址。"
            )
        }

        val timeoutSec = (environment?.timeoutSeconds ?: 30).coerceIn(3, 120).toLong()
        val client = baseClient.newBuilder()
            .connectTimeout(timeoutSec, TimeUnit.SECONDS)
            .readTimeout(timeoutSec, TimeUnit.SECONDS)
            .writeTimeout(timeoutSec, TimeUnit.SECONDS)
            .build()

        val requestBuilder = Request.Builder().url(resolvedUrl)

        // Merge environment default headers first, then endpoint-specific headers
        val envHeaders = KeyValueSerializer.fromJson(environment?.defaultHeadersJson)
        val mergedHeaders = linkedMapOf<String, String>()
        envHeaders.filter { it.enabled && it.key.isNotBlank() }.forEach {
            mergedHeaders[it.key.trim()] = it.value
        }
        endpointHeaders.filter { it.enabled && it.key.isNotBlank() }.forEach {
            mergedHeaders[it.key.trim()] = it.value
        }

        // Apply Authentication
        val effectiveAuthType = overrideAuthType ?: AuthType.fromString(environment?.authType ?: "NONE")
        val effectiveToken = overrideAuthToken ?: environment?.authToken.orEmpty()
        val effectiveKeyHeader = (overrideApiKeyHeader ?: environment?.apiKeyHeaderName.orEmpty())
            .ifBlank { "X-API-Key" }

        when (effectiveAuthType) {
            AuthType.NONE -> Unit
            AuthType.BEARER -> {
                if (effectiveToken.isNotBlank()) {
                    val headerValue = if (effectiveToken.startsWith("Bearer ", ignoreCase = true)) {
                        effectiveToken.trim()
                    } else {
                        "Bearer ${effectiveToken.trim()}"
                    }
                    mergedHeaders["Authorization"] = headerValue
                }
            }
            AuthType.API_KEY -> {
                if (effectiveToken.isNotBlank()) {
                    mergedHeaders[effectiveKeyHeader] = effectiveToken.trim()
                }
            }
            AuthType.BASIC -> {
                if (effectiveToken.isNotBlank()) {
                    val encoded = Base64.encodeToString(
                        effectiveToken.trim().toByteArray(Charsets.UTF_8),
                        Base64.NO_WRAP
                    )
                    mergedHeaders["Authorization"] = "Basic $encoded"
                }
            }
        }

        if (method.supportsBody && bodyText.isNotBlank() && mergedHeaders.keys.none { it.equals("Content-Type", ignoreCase = true) }) {
            mergedHeaders["Content-Type"] = "application/json; charset=utf-8"
        }

        mergedHeaders.forEach { (k, v) ->
            try {
                requestBuilder.header(k, v)
            } catch (_: IllegalArgumentException) {
                // Skip invalid header characters safely
            }
        }

        val requestBody = if (method.supportsBody) {
            val mediaType = (mergedHeaders.entries.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value
                ?: "application/json; charset=utf-8").toMediaType()
            if (bodyText.isNotEmpty() || method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.PATCH) {
                bodyText.toRequestBody(mediaType)
            } else {
                null
            }
        } else {
            null
        }

        requestBuilder.method(method.name, requestBody)

        val startNanos = System.nanoTime()
        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                val rawBytes = response.body?.bytes() ?: ByteArray(0)
                val sizeBytes = rawBytes.size.toLong()
                val rawText = if (rawBytes.size > 512_000) {
                    String(rawBytes, 0, 512_000, Charsets.UTF_8) + "\n\n... [响应体超过 512KB，已截断显示]"
                } else {
                    String(rawBytes, Charsets.UTF_8)
                }
                val formattedBody = JsonFormatter.prettyPrint(rawText)
                val respHeaders = linkedMapOf<String, String>()
                for (i in 0 until response.headers.size) {
                    respHeaders[response.headers.name(i)] = response.headers.value(i)
                }

                ApiResponseResult(
                    isSuccess = response.isSuccessful,
                    statusCode = response.code,
                    statusMessage = response.message.ifBlank { httpReasonFallback(response.code) },
                    resolvedUrl = response.request.url.toString(),
                    latencyMs = elapsedMs,
                    responseSizeBytes = sizeBytes,
                    responseHeaders = respHeaders,
                    responseBody = formattedBody,
                    errorMessage = if (response.isSuccessful) null else "HTTP ${response.code} ${response.message}"
                )
            }
        } catch (e: Exception) {
            val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            val friendlyError = when (e) {
                is UnknownHostException -> "无法解析服务器域名，请检查网络连接或 Base URL 是否正确。"
                is SocketTimeoutException -> "请求超时（超过 ${timeoutSec}s），请检查服务负载或调大超时时间。"
                is SSLException -> "HTTPS/TLS 握手失败：${e.localizedMessage ?: "证书校验异常"}"
                is IOException -> "网络连接失败：${e.localizedMessage ?: e.javaClass.simpleName}"
                else -> "请求异常：${e.localizedMessage ?: e.javaClass.simpleName}"
            }
            ApiResponseResult(
                isSuccess = false,
                statusCode = null,
                statusMessage = "连接失败",
                resolvedUrl = resolvedUrl,
                latencyMs = elapsedMs,
                responseSizeBytes = 0L,
                responseHeaders = emptyMap(),
                responseBody = "",
                errorMessage = friendlyError
            )
        }
    }

    fun buildResolvedUrl(
        baseUrl: String,
        rawPathOrUrl: String,
        queryParams: List<KeyValuePair>
    ): String? {
        val trimmedPath = rawPathOrUrl.trim()
        val combined = when {
            trimmedPath.startsWith("http://", ignoreCase = true) ||
                trimmedPath.startsWith("https://", ignoreCase = true) -> trimmedPath
            baseUrl.isBlank() -> return null
            trimmedPath.isEmpty() -> baseUrl.trim()
            else -> {
                val cleanBase = baseUrl.trim().trimEnd('/')
                val cleanPath = trimmedPath.trimStart('/')
                "$cleanBase/$cleanPath"
            }
        }
        val parsed = combined.toHttpUrlOrNull() ?: return null
        val builder = parsed.newBuilder()
        queryParams
            .filter { it.enabled && it.key.isNotBlank() }
            .forEach { param ->
                builder.addQueryParameter(param.key.trim(), param.value)
            }
        return builder.build().toString()
    }

    private fun httpReasonFallback(code: Int): String = when (code) {
        in 200..299 -> "OK"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        405 -> "Method Not Allowed"
        429 -> "Too Many Requests"
        500 -> "Internal Server Error"
        502 -> "Bad Gateway"
        503 -> "Service Unavailable"
        else -> "HTTP $code"
    }
}
