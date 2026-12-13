package com.example.data.repository

import com.example.data.local.ApiEndpointDao
import com.example.data.local.ApiEndpointEntity
import com.example.data.local.ApiEnvironmentDao
import com.example.data.local.ApiEnvironmentEntity
import com.example.data.local.RequestHistoryDao
import com.example.data.local.RequestHistoryEntity
import com.example.data.model.ApiResponseResult
import com.example.data.model.AuthType
import com.example.data.model.HttpMethod
import com.example.data.model.JsonFormatter
import com.example.data.model.KeyValuePair
import com.example.data.model.KeyValueSerializer
import com.example.data.network.ApiExecutor
import kotlinx.coroutines.flow.Flow

class ApiRepository(
    private val environmentDao: ApiEnvironmentDao,
    private val endpointDao: ApiEndpointDao,
    private val historyDao: RequestHistoryDao,
    private val executor: ApiExecutor = ApiExecutor()
) {
    val environments: Flow<List<ApiEnvironmentEntity>> = environmentDao.observeAll()
    val activeEnvironment: Flow<ApiEnvironmentEntity?> = environmentDao.observeActive()
    val endpoints: Flow<List<ApiEndpointEntity>> = endpointDao.observeAll()
    val pinnedEndpoints: Flow<List<ApiEndpointEntity>> = endpointDao.observePinned()
    val recentHistory: Flow<List<RequestHistoryEntity>> = historyDao.observeRecent()

    suspend fun ensureStarterData() {
        if (environmentDao.count() == 0) {
            environmentDao.insert(
                ApiEnvironmentEntity(
                    name = "我的 API 服务",
                    baseUrl = "",
                    authType = AuthType.BEARER.name,
                    authToken = "",
                    apiKeyHeaderName = "X-API-Key",
                    defaultHeadersJson = KeyValueSerializer.toJson(
                        listOf(KeyValuePair(key = "Accept", value = "application/json", enabled = true))
                    ),
                    timeoutSeconds = 30,
                    isActive = true
                )
            )
        }
        if (endpointDao.count() == 0) {
            endpointDao.insert(
                ApiEndpointEntity(
                    name = "服务健康检查",
                    description = "检查 API 网关或后端服务是否在线（可编辑路径）",
                    groupName = "基础监控",
                    method = HttpMethod.GET.name,
                    path = "/get",
                    isPinnedToDashboard = true
                )
            )
            endpointDao.insert(
                ApiEndpointEntity(
                    name = "获取业务数据",
                    description = "发送带查询参数的 GET 请求",
                    groupName = "业务接口",
                    method = HttpMethod.GET.name,
                    path = "/anything/items",
                    queryParamsJson = KeyValueSerializer.toJson(
                        listOf(KeyValuePair(key = "page", value = "1", enabled = true))
                    ),
                    isPinnedToDashboard = true
                )
            )
            endpointDao.insert(
                ApiEndpointEntity(
                    name = "提交 JSON 数据",
                    description = "发送 POST JSON Payload 到你的接口",
                    groupName = "业务接口",
                    method = HttpMethod.POST.name,
                    path = "/post",
                    bodyJson = "{\n  \"action\": \"ping\",\n  \"source\": \"android_client\"\n}",
                    isPinnedToDashboard = true
                )
            )
        }
    }

    suspend fun saveEnvironment(env: ApiEnvironmentEntity): Long {
        return if (env.id == 0L) {
            val newId = environmentDao.insert(env)
            if (env.isActive) environmentDao.setActive(newId)
            newId
        } else {
            environmentDao.update(env)
            if (env.isActive) environmentDao.setActive(env.id)
            env.id
        }
    }

    suspend fun setActiveEnvironment(id: Long) {
        environmentDao.setActive(id)
    }

    suspend fun deleteEnvironment(id: Long) {
        environmentDao.deleteById(id)
        if (environmentDao.getActiveOnce() == null) {
            // Activate first remaining env if needed via count check handled in VM/DB
        }
    }

    suspend fun testEnvironmentConnection(env: ApiEnvironmentEntity): ApiResponseResult {
        val result = executor.execute(
            environment = env,
            method = HttpMethod.GET,
            rawPathOrUrl = "",
            queryParams = emptyList(),
            endpointHeaders = emptyList(),
            bodyText = ""
        )
        if (env.id != 0L) {
            environmentDao.updateHealth(
                id = env.id,
                latencyMs = result.latencyMs,
                statusCode = result.statusCode,
                checkedAt = result.executedAt
            )
        }
        return result
    }

    suspend fun saveEndpoint(endpoint: ApiEndpointEntity): Long {
        return if (endpoint.id == 0L) {
            endpointDao.insert(endpoint)
        } else {
            endpointDao.update(endpoint)
            endpoint.id
        }
    }

    suspend fun toggleEndpointPin(id: Long, pinned: Boolean) {
        endpointDao.setPinned(id, pinned)
    }

    suspend fun deleteEndpoint(id: Long) {
        endpointDao.deleteById(id)
    }

    suspend fun executeEndpoint(endpoint: ApiEndpointEntity): ApiResponseResult {
        val env = environmentDao.getActiveOnce()
        val result = executor.execute(
            environment = env,
            method = HttpMethod.fromString(endpoint.method),
            rawPathOrUrl = endpoint.path,
            queryParams = KeyValueSerializer.fromJson(endpoint.queryParamsJson),
            endpointHeaders = KeyValueSerializer.fromJson(endpoint.headersJson),
            bodyText = endpoint.bodyJson
        )
        val snippet = when {
            result.errorMessage != null && result.responseBody.isBlank() -> result.errorMessage
            result.responseBody.isNotBlank() -> JsonFormatter.extractPreviewLines(result.responseBody, 4)
            else -> "${result.statusCode ?: "--"} ${result.statusMessage}"
        }
        endpointDao.updateLastRun(
            id = endpoint.id,
            statusCode = result.statusCode,
            latencyMs = result.latencyMs,
            snippet = snippet,
            runAt = result.executedAt
        )
        recordHistory(
            endpointName = endpoint.name,
            method = HttpMethod.fromString(endpoint.method),
            requestBody = endpoint.bodyJson,
            requestHeaders = KeyValueSerializer.fromJson(endpoint.headersJson)
                .filter { it.enabled && it.key.isNotBlank() }
                .associate { it.key to it.value },
            result = result
        )
        return result
    }

    suspend fun executeAdHocRequest(
        endpointName: String,
        method: HttpMethod,
        rawPathOrUrl: String,
        queryParams: List<KeyValuePair>,
        headers: List<KeyValuePair>,
        bodyText: String,
        overrideAuthType: AuthType?,
        overrideAuthToken: String?,
        overrideApiKeyHeader: String?
    ): ApiResponseResult {
        val env = environmentDao.getActiveOnce()
        val result = executor.execute(
            environment = env,
            method = method,
            rawPathOrUrl = rawPathOrUrl,
            queryParams = queryParams,
            endpointHeaders = headers,
            bodyText = bodyText,
            overrideAuthType = overrideAuthType,
            overrideAuthToken = overrideAuthToken,
            overrideApiKeyHeader = overrideApiKeyHeader
        )
        recordHistory(
            endpointName = endpointName.ifBlank { rawPathOrUrl.ifBlank { "临时请求" } },
            method = method,
            requestBody = bodyText,
            requestHeaders = headers.filter { it.enabled && it.key.isNotBlank() }.associate { it.key to it.value },
            result = result
        )
        return result
    }

    fun buildPreviewUrl(baseUrl: String, pathOrUrl: String, params: List<KeyValuePair>): String {
        return executor.buildResolvedUrl(baseUrl, pathOrUrl, params)
            ?: if (baseUrl.isBlank()) "未配置 Base URL（可直接输入 https://... 完整地址）" else "$baseUrl/$pathOrUrl"
    }

    private suspend fun recordHistory(
        endpointName: String,
        method: HttpMethod,
        requestBody: String,
        requestHeaders: Map<String, String>,
        result: ApiResponseResult
    ) {
        historyDao.insert(
            RequestHistoryEntity(
                endpointName = endpointName,
                method = method.name,
                fullUrl = result.resolvedUrl,
                requestHeadersJson = KeyValueSerializer.headersMapToJson(requestHeaders),
                requestBody = requestBody,
                statusCode = result.statusCode,
                statusMessage = result.statusMessage,
                latencyMs = result.latencyMs,
                responseSizeBytes = result.responseSizeBytes,
                responseHeadersJson = KeyValueSerializer.headersMapToJson(result.responseHeaders),
                responseBody = result.responseBody,
                errorMessage = result.errorMessage,
                executedAt = result.executedAt
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }
}
