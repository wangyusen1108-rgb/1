package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.SecureApiSettings
import com.example.data.model.AuthType
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SettingsScreen(
    settings: SecureApiSettings,
    isTestingConnection: Boolean,
    onSaveSettings: (
        baseUrl: String,
        apiKey: String,
        authType: AuthType,
        apiKeyHeaderName: String,
        autoSync: Boolean
    ) -> Unit,
    onTestSettingsConnection: (
        baseUrl: String,
        apiKey: String,
        authType: AuthType,
        apiKeyHeaderName: String
    ) -> Unit,
    onClearApiKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    var baseUrl by remember { mutableStateOf(settings.customBaseUrl) }
    var apiKey by remember { mutableStateOf(settings.apiKey) }
    var authType by remember { mutableStateOf(settings.authType) }
    var apiKeyHeader by remember { mutableStateOf(settings.apiKeyHeaderName) }
    var autoSync by remember { mutableStateOf(settings.autoSyncActiveEnv) }
    var showApiKey by remember { mutableStateOf(false) }

    // Sync local draft fields when DataStore finishes initial load or clears key
    LaunchedEffect(settings) {
        baseUrl = settings.customBaseUrl
        apiKey = settings.apiKey
        authType = settings.authType
        apiKeyHeader = settings.apiKeyHeaderName
        autoSync = settings.autoSyncActiveEnv
    }

    val urlTrimmed = baseUrl.trim()
    val isUrlInvalid = urlTrimmed.isNotEmpty() &&
        !urlTrimmed.startsWith("http://", ignoreCase = true) &&
        !urlTrimmed.startsWith("https://", ignoreCase = true)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "API 安全设置",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "配置并安全保存你的 API Key 与自定义服务器地址",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Security Status Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = EmeraldOk.copy(alpha = 0.12f)
                ),
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    EmeraldOk.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = "本地加密存储状态",
                        tint = EmeraldOk,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Android Keystore AES-256-GCM 本地加密",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.apiKey.isNotBlank()) {
                                "API Key 已加密持久化保存在设备本地，仅在发起请求时在内存中解密注入。"
                            } else {
                                "所有配置均保存在设备本地 DataStore 中，密钥将经由系统 Keystore 加密存储。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Credentials & Endpoint Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("自定义 API Base URL") },
                        placeholder = { Text("https://api.yourdomain.com") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Link, contentDescription = null)
                        },
                        isError = isUrlInvalid,
                        supportingText = {
                            if (isUrlInvalid) {
                                Text("URL 请以 https:// 或 http:// 开头")
                            } else {
                                Text("支持公网域名或局域网调试地址（如 http://192.168.1.10:8080）")
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_baseurl_input")
                    )

                    Text(
                        text = "API Key 鉴权方式",
                        style = MaterialTheme.typography.titleSmall
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AuthType.entries.forEachIndexed { index, type ->
                            SegmentedButton(
                                selected = authType == type,
                                onClick = { authType = type },
                                shape = SegmentedButtonDefaults.itemShape(index, AuthType.entries.size)
                            ) {
                                Text(
                                    text = when (type) {
                                        AuthType.NONE -> "无"
                                        AuthType.BEARER -> "Bearer"
                                        AuthType.API_KEY -> "Header"
                                        AuthType.BASIC -> "Basic"
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (authType == AuthType.API_KEY) {
                        OutlinedTextField(
                            value = apiKeyHeader,
                            onValueChange = { apiKeyHeader = it },
                            label = { Text("自定义请求头名称") },
                            placeholder = { Text("X-API-Key") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_header_input")
                        )
                    }

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = {
                            Text(
                                when (authType) {
                                    AuthType.BEARER -> "API Key / Bearer Token"
                                    AuthType.API_KEY -> "API Key 密钥"
                                    AuthType.BASIC -> "凭证 (username:password)"
                                    AuthType.NONE -> "API Key（当前模式不随请求发送）"
                                }
                            )
                        },
                        placeholder = { Text("输入你的 API Key...") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Key, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showApiKey) "隐藏 API Key" else "显示 API Key"
                                )
                            }
                        },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_apikey_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "保存时同步到当前 API 环境",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "开启后，工作台和调试台会立即使用此 Base URL 与 API Key",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoSync,
                                onCheckedChange = { autoSync = it },
                                modifier = Modifier.testTag("settings_autosync_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveSettings(baseUrl, apiKey, authType, apiKeyHeader, autoSync)
                            },
                            enabled = !isUrlInvalid,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("保存配置")
                        }

                        FilledTonalButton(
                            onClick = {
                                onTestSettingsConnection(baseUrl, apiKey, authType, apiKeyHeader)
                            },
                            enabled = !isTestingConnection && urlTrimmed.isNotEmpty() && !isUrlInvalid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_test_button")
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("验证连接")
                            }
                        }
                    }

                    if (settings.apiKey.isNotBlank() || apiKey.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                apiKey = ""
                                onClearApiKey()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_clear_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("清除已保存的 API Key")
                        }
                    }
                }
            }
        }

        // Storage Summary Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "本地安全存储说明",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "• Base URL 与鉴权设置通过 Jetpack DataStore 持久化。\n• API Key 使用 Android Keystore 生成的 256 位 AES-GCM 密钥加密后再写入磁盘，不会以明文形式存储。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
