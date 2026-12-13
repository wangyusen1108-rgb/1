package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class HttpMethod(val label: String, val supportsBody: Boolean) {
    GET("GET", false),
    POST("POST", true),
    PUT("PUT", true),
    PATCH("PATCH", true),
    DELETE("DELETE", true);

    companion object {
        fun fromString(value: String): HttpMethod =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: GET
    }
}

enum class AuthType(val displayName: String) {
    NONE("无鉴权"),
    BEARER("Bearer Token"),
    API_KEY("API Key Header"),
    BASIC("Basic Auth");

    companion object {
        fun fromString(value: String): AuthType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

data class KeyValuePair(
    val id: String = UUID.randomUUID().toString(),
    val key: String = "",
    val value: String = "",
    val enabled: Boolean = true
)

object KeyValueSerializer {
    fun toJson(items: List<KeyValuePair>): String {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("key", item.key)
            obj.put("value", item.value)
            obj.put("enabled", item.enabled)
            array.put(obj)
        }
        return array.toString()
    }

    fun fromJson(raw: String?): List<KeyValuePair> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        KeyValuePair(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            key = obj.optString("key", ""),
                            value = obj.optString("value", ""),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun headersMapFromJson(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k, ""))
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun headersMapToJson(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}

object JsonFormatter {
    fun prettyPrint(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> raw
            }
        } catch (_: Exception) {
            raw
        }
    }

    fun isValidJson(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        return try {
            when {
                trimmed.startsWith("{") -> {
                    JSONObject(trimmed)
                    true
                }
                trimmed.startsWith("[") -> {
                    JSONArray(trimmed)
                    true
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun extractPreviewLines(raw: String?, maxLines: Int = 4): String {
        if (raw.isNullOrBlank()) return ""
        val formatted = prettyPrint(raw)
        return formatted.lines().take(maxLines).joinToString("\n")
    }
}

data class ApiResponseResult(
    val isSuccess: Boolean,
    val statusCode: Int?,
    val statusMessage: String,
    val resolvedUrl: String,
    val latencyMs: Long,
    val responseSizeBytes: Long,
    val responseHeaders: Map<String, String>,
    val responseBody: String,
    val errorMessage: String? = null,
    val executedAt: Long = System.currentTimeMillis()
)
