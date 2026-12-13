package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ApiEndpointEntity
import com.example.data.local.ApiEnvironmentEntity
import com.example.data.local.AppDatabase
import com.example.data.local.RequestHistoryEntity
import com.example.data.local.SecureApiSettings
import com.example.data.local.SecureApiSettingsStore
import com.example.data.model.ApiResponseResult
import com.example.data.model.AuthType
import com.example.data.model.HttpMethod
import com.example.data.model.JsonFormatter
import com.example.data.model.KeyValuePair
import com.example.data.model.KeyValueSerializer
import com.example.data.repository.ApiRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    DASHBOARD,
    STUDIO,
    COLLECTIONS,
    ENVIRONMENTS,
    SETTINGS
}

data class StudioUiState(
    val editingEndpointId: Long? = null,
    val name: String = "",
    val description: String = "",
    val groupName: String = "默认分组",
    val method: HttpMethod = HttpMethod.GET,
    val pathOrUrl: String = "/get",
    val queryParams: List<KeyValuePair> = emptyList(),
    val headers: List<KeyValuePair> = emptyList(),
    val bodyJson: String = "",
    val isPinned: Boolean = true,
    val overrideAuth: Boolean = false,
    val authType: AuthType = AuthType.NONE,
    val authToken: String = "",
    val apiKeyHeaderName: String = "X-API-Key",
    val isSending: Boolean = false,
    val response: ApiResponseResult? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ApiRepository
    private val secureSettingsStore: SecureApiSettingsStore

    init {
        val db = AppDatabase.getInstance(application)
        repository = ApiRepository(
            environmentDao = db.environmentDao(),
            endpointDao = db.endpointDao(),
            historyDao = db.historyDao()
        )
        secureSettingsStore = SecureApiSettingsStore(application)
        viewModelScope.launch {
            repository.ensureStarterData()
            val savedSettings = secureSettingsStore.settingsFlow.first()
            if (savedSettings.autoSyncActiveEnv && savedSettings.hasSavedCredentials) {
                syncSettingsToActiveEnvironment(
                    baseUrl = savedSettings.customBaseUrl,
                    apiKey = savedSettings.apiKey,
                    authType = savedSettings.authType,
                    apiKeyHeaderName = savedSettings.apiKeyHeaderName
                )
            }
        }
    }

    val secureSettings: StateFlow<SecureApiSettings> = secureSettingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SecureApiSettings())

    val environments: StateFlow<List<ApiEnvironmentEntity>> = repository.environments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEnvironment: StateFlow<ApiEnvironmentEntity?> = repository.activeEnvironment
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val endpoints: StateFlow<List<ApiEndpointEntity>> = repository.endpoints
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedEndpoints: StateFlow<List<ApiEndpointEntity>> = repository.pinnedEndpoints
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<RequestHistoryEntity>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val _runningEndpointIds = MutableStateFlow<Set<Long>>(emptySet())
    val runningEndpointIds: StateFlow<Set<Long>> = _runningEndpointIds.asStateFlow()

    private val _isTestingEnv = MutableStateFlow(false)
    val isTestingEnv: StateFlow<Boolean> = _isTestingEnv.asStateFlow()

    private val _inspectedResponse = MutableStateFlow<Pair<String, ApiResponseResult>?>(null)
    val inspectedResponse: StateFlow<Pair<String, ApiResponseResult>?> = _inspectedResponse.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun dismissInspectedResponse() {
        _inspectedResponse.value = null
    }

    fun inspectHistoryItem(item: RequestHistoryEntity) {
        val result = ApiResponseResult(
            isSuccess = item.statusCode != null && item.statusCode in 200..299,
            statusCode = item.statusCode,
            statusMessage = item.statusMessage,
            resolvedUrl = item.fullUrl,
            latencyMs = item.latencyMs,
            responseSizeBytes = item.responseSizeBytes,
            responseHeaders = KeyValueSerializer.headersMapFromJson(item.responseHeadersJson),
            responseBody = item.responseBody,
            errorMessage = item.errorMessage,
            executedAt = item.executedAt
        )
        _inspectedResponse.value = item.endpointName to result
    }

    fun runPinnedEndpoint(endpoint: ApiEndpointEntity, openInspectorOnComplete: Boolean = false) {
        if (_runningEndpointIds.value.contains(endpoint.id)) return
        viewModelScope.launch {
            _runningEndpointIds.update { it + endpoint.id }
            val result = repository.executeEndpoint(endpoint)
            _runningEndpointIds.update { it - endpoint.id }
            if (openInspectorOnComplete) {
                _inspectedResponse.value = endpoint.name to result
            } else {
                val msg = if (result.isSuccess) {
                    "${endpoint.name}：${result.statusCode} (${result.latencyMs}ms)"
                } else {
                    "${endpoint.name} 失败：${result.errorMessage ?: "HTTP ${result.statusCode}"}"
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun loadEndpointIntoStudio(endpoint: ApiEndpointEntity) {
        _studioState.value = StudioUiState(
            editingEndpointId = endpoint.id,
            name = endpoint.name,
            description = endpoint.description,
            groupName = endpoint.groupName,
            method = HttpMethod.fromString(endpoint.method),
            pathOrUrl = endpoint.path,
            queryParams = KeyValueSerializer.fromJson(endpoint.queryParamsJson),
            headers = KeyValueSerializer.fromJson(endpoint.headersJson),
            bodyJson = endpoint.bodyJson,
            isPinned = endpoint.isPinnedToDashboard
        )
        _currentTab.value = AppTab.STUDIO
    }

    fun loadHistoryIntoStudio(item: RequestHistoryEntity) {
        val headersList = KeyValueSerializer.headersMapFromJson(item.requestHeadersJson)
            .map { (k, v) -> KeyValuePair(key = k, value = v, enabled = true) }
        _studioState.value = StudioUiState(
            name = item.endpointName,
            method = HttpMethod.fromString(item.method),
            pathOrUrl = item.fullUrl,
            headers = headersList,
            bodyJson = item.requestBody
        )
        _currentTab.value = AppTab.STUDIO
    }

    fun startNewStudioRequest() {
        _studioState.value = StudioUiState(
            method = HttpMethod.GET,
            pathOrUrl = "",
            name = ""
        )
        _currentTab.value = AppTab.STUDIO
    }

    fun updateStudioMethod(method: HttpMethod) {
        _studioState.update { it.copy(method = method) }
    }

    fun updateStudioPath(path: String) {
        _studioState.update { it.copy(pathOrUrl = path) }
    }

    fun updateStudioQueryParams(params: List<KeyValuePair>) {
        _studioState.update { it.copy(queryParams = params) }
    }

    fun updateStudioHeaders(headers: List<KeyValuePair>) {
        _studioState.update { it.copy(headers = headers) }
    }

    fun updateStudioBody(body: String) {
        _studioState.update { it.copy(bodyJson = body) }
    }

    fun formatStudioBodyJson() {
        _studioState.update { state ->
            state.copy(bodyJson = JsonFormatter.prettyPrint(state.bodyJson))
        }
    }

    fun updateStudioAuthOverride(
        override: Boolean,
        authType: AuthType = _studioState.value.authType,
        token: String = _studioState.value.authToken,
        apiKeyHeader: String = _studioState.value.apiKeyHeaderName
    ) {
        _studioState.update {
            it.copy(
                overrideAuth = override,
                authType = authType,
                authToken = token,
                apiKeyHeaderName = apiKeyHeader
            )
        }
    }

    fun resolvePreviewUrl(baseUrl: String, pathOrUrl: String, params: List<KeyValuePair>): String {
        return repository.buildPreviewUrl(baseUrl, pathOrUrl, params)
    }

    fun sendStudioRequest() {
        val current = _studioState.value
        if (current.isSending) return
        viewModelScope.launch {
            _studioState.update { it.copy(isSending = true) }
            val result = repository.executeAdHocRequest(
                endpointName = current.name,
                method = current.method,
                rawPathOrUrl = current.pathOrUrl,
                queryParams = current.queryParams,
                headers = current.headers,
                bodyText = current.bodyJson,
                overrideAuthType = if (current.overrideAuth) current.authType else null,
                overrideAuthToken = if (current.overrideAuth) current.authToken else null,
                overrideApiKeyHeader = if (current.overrideAuth) current.apiKeyHeaderName else null
            )
            _studioState.update { it.copy(isSending = false, response = result) }
        }
    }

    fun saveStudioAsEndpoint(
        name: String,
        description: String,
        groupName: String,
        pinToDashboard: Boolean,
        saveAsNew: Boolean = false
    ) {
        val current = _studioState.value
        viewModelScope.launch {
            val targetId = if (saveAsNew) 0L else (current.editingEndpointId ?: 0L)
            val entity = ApiEndpointEntity(
                id = targetId,
                name = name.trim().ifBlank { current.pathOrUrl.ifBlank { "未命名接口" } },
                description = description.trim(),
                groupName = groupName.trim().ifBlank { "默认分组" },
                method = current.method.name,
                path = current.pathOrUrl.trim(),
                queryParamsJson = KeyValueSerializer.toJson(current.queryParams),
                headersJson = KeyValueSerializer.toJson(current.headers),
                bodyJson = current.bodyJson,
                isPinnedToDashboard = pinToDashboard,
                lastStatusCode = current.response?.statusCode,
                lastLatencyMs = current.response?.latencyMs,
                lastResponseSnippet = current.response?.let { JsonFormatter.extractPreviewLines(it.responseBody, 4) }
            )
            val savedId = repository.saveEndpoint(entity)
            _studioState.update {
                it.copy(
                    editingEndpointId = savedId,
                    name = entity.name,
                    description = entity.description,
                    groupName = entity.groupName,
                    isPinned = pinToDashboard
                )
            }
            _snackbarEvents.tryEmit("已保存接口「${entity.name}」")
        }
    }

    fun toggleEndpointPin(endpoint: ApiEndpointEntity) {
        viewModelScope.launch {
            val next = !endpoint.isPinnedToDashboard
            repository.toggleEndpointPin(endpoint.id, next)
            _snackbarEvents.tryEmit(if (next) "已置顶到工作台" else "已从工作台取消置顶")
        }
    }

    fun deleteEndpoint(endpoint: ApiEndpointEntity) {
        viewModelScope.launch {
            repository.deleteEndpoint(endpoint.id)
            _snackbarEvents.tryEmit("已删除「${endpoint.name}」")
        }
    }

    fun saveEnvironment(env: ApiEnvironmentEntity) {
        viewModelScope.launch {
            val savedId = repository.saveEnvironment(env)
            if (env.isActive) {
                repository.setActiveEnvironment(savedId)
            }
            _snackbarEvents.tryEmit("已保存环境「${env.name}」")
        }
    }

    fun quickConfigureDemoUrl() {
        viewModelScope.launch {
            val current = activeEnvironment.value
            if (current != null) {
                val updated = current.copy(
                    name = if (current.name == "我的 API 服务") "公共调试网关 (httpbin.org)" else current.name,
                    baseUrl = "https://httpbin.org",
                    authType = AuthType.NONE.name
                )
                repository.saveEnvironment(updated)
                _snackbarEvents.tryEmit("已填入 https://httpbin.org，可直接测试接口请求")
            }
        }
    }

    fun activateEnvironment(env: ApiEnvironmentEntity) {
        viewModelScope.launch {
            repository.setActiveEnvironment(env.id)
            _snackbarEvents.tryEmit("已切换至「${env.name}」")
        }
    }

    fun deleteEnvironment(env: ApiEnvironmentEntity) {
        viewModelScope.launch {
            val all = environments.value
            if (all.size <= 1) {
                _snackbarEvents.tryEmit("至少保留一个 API 环境配置")
                return@launch
            }
            repository.deleteEnvironment(env.id)
            if (env.isActive) {
                all.firstOrNull { it.id != env.id }?.let { repository.setActiveEnvironment(it.id) }
            }
            _snackbarEvents.tryEmit("已删除环境「${env.name}」")
        }
    }

    fun testEnvironment(env: ApiEnvironmentEntity) {
        if (_isTestingEnv.value) return
        viewModelScope.launch {
            _isTestingEnv.value = true
            val result = repository.testEnvironmentConnection(env)
            _isTestingEnv.value = false
            val msg = if (result.statusCode != null) {
                "连通成功：HTTP ${result.statusCode} · ${result.latencyMs}ms"
            } else {
                result.errorMessage ?: "无法连接服务器"
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _snackbarEvents.tryEmit("已清空请求历史")
        }
    }

    fun saveSecureSettings(
        baseUrl: String,
        apiKey: String,
        authType: AuthType,
        apiKeyHeaderName: String,
        autoSync: Boolean
    ) {
        viewModelScope.launch {
            secureSettingsStore.saveSettings(
                baseUrl = baseUrl,
                apiKey = apiKey,
                authType = authType,
                apiKeyHeaderName = apiKeyHeaderName,
                autoSyncActiveEnv = autoSync
            )
            if (autoSync) {
                syncSettingsToActiveEnvironment(
                    baseUrl = baseUrl.trim(),
                    apiKey = apiKey.trim(),
                    authType = authType,
                    apiKeyHeaderName = apiKeyHeaderName.trim().ifBlank { "X-API-Key" }
                )
            }
            _snackbarEvents.tryEmit("API Key 与 Base URL 已加密保存至本地")
        }
    }

    fun clearSavedApiKey() {
        viewModelScope.launch {
            secureSettingsStore.clearApiKey()
            val active = activeEnvironment.value
            if (active != null && secureSettings.value.autoSyncActiveEnv) {
                repository.saveEnvironment(active.copy(authToken = ""))
            }
            _snackbarEvents.tryEmit("已清除本地保存的 API Key")
        }
    }

    fun testSettingsConnection(
        baseUrl: String,
        apiKey: String,
        authType: AuthType,
        apiKeyHeaderName: String
    ) {
        if (_isTestingEnv.value) return
        viewModelScope.launch {
            _isTestingEnv.value = true
            val tempEnv = (activeEnvironment.value ?: ApiEnvironmentEntity(
                name = "自定义设置测试",
                baseUrl = baseUrl.trim(),
                isActive = true
            )).copy(
                baseUrl = baseUrl.trim(),
                authType = authType.name,
                authToken = apiKey.trim(),
                apiKeyHeaderName = apiKeyHeaderName.trim().ifBlank { "X-API-Key" }
            )
            val result = repository.testEnvironmentConnection(tempEnv)
            _isTestingEnv.value = false
            val msg = if (result.statusCode != null) {
                "验证成功：HTTP ${result.statusCode} · ${result.latencyMs}ms"
            } else {
                result.errorMessage ?: "连接失败"
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    private suspend fun syncSettingsToActiveEnvironment(
        baseUrl: String,
        apiKey: String,
        authType: AuthType,
        apiKeyHeaderName: String
    ) {
        val current = environments.value.firstOrNull { it.isActive } ?: environments.value.firstOrNull()
        if (current != null) {
            val updated = current.copy(
                baseUrl = baseUrl.ifBlank { current.baseUrl },
                authType = authType.name,
                authToken = apiKey,
                apiKeyHeaderName = apiKeyHeaderName.ifBlank { "X-API-Key" },
                isActive = true
            )
            repository.saveEnvironment(updated)
        } else {
            val newEnv = ApiEnvironmentEntity(
                name = "我的 API 服务",
                baseUrl = baseUrl,
                authType = authType.name,
                authToken = apiKey,
                apiKeyHeaderName = apiKeyHeaderName.ifBlank { "X-API-Key" },
                isActive = true
            )
            repository.saveEnvironment(newEnv)
        }
    }
}
