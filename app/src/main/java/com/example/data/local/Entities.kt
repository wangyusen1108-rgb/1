package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "api_environments")
data class ApiEnvironmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val authType: String = "NONE",
    val authToken: String = "",
    val apiKeyHeaderName: String = "X-API-Key",
    val defaultHeadersJson: String = "[]",
    val timeoutSeconds: Int = 30,
    val isActive: Boolean = false,
    val lastLatencyMs: Long? = null,
    val lastStatusCode: Int? = null,
    val lastCheckedAt: Long? = null
)

@Entity(tableName = "api_endpoints")
data class ApiEndpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val groupName: String = "默认分组",
    val method: String = "GET",
    val path: String = "",
    val queryParamsJson: String = "[]",
    val headersJson: String = "[]",
    val bodyJson: String = "",
    val isPinnedToDashboard: Boolean = true,
    val lastStatusCode: Int? = null,
    val lastLatencyMs: Long? = null,
    val lastResponseSnippet: String? = null,
    val lastRunAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "request_history")
data class RequestHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val endpointName: String,
    val method: String,
    val fullUrl: String,
    val requestHeadersJson: String = "{}",
    val requestBody: String = "",
    val statusCode: Int? = null,
    val statusMessage: String = "",
    val latencyMs: Long = 0,
    val responseSizeBytes: Long = 0,
    val responseHeadersJson: String = "{}",
    val responseBody: String = "",
    val errorMessage: String? = null,
    val executedAt: Long = System.currentTimeMillis()
)
