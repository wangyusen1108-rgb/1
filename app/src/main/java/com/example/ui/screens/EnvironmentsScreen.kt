package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiEnvironmentEntity
import com.example.data.model.AuthType
import com.example.data.model.KeyValuePair
import com.example.data.model.KeyValueSerializer
import com.example.ui.components.KeyValueEditor
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun EnvironmentsScreen(
    environments: List<ApiEnvironmentEntity>,
    isTestingEnv: Boolean,
    onActivateEnv: (ApiEnvironmentEntity) -> Unit,
    onTestEnv: (ApiEnvironmentEntity) -> Unit,
    onSaveEnv: (ApiEnvironmentEntity) -> Unit,
    onDeleteEnv: (ApiEnvironmentEntity) -> Unit,
    onQuickFillDemoUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingEnv by remember { mutableStateOf<ApiEnvironmentEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "API 环境管理",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "切换生产、测试或本地内网服务地址与鉴权方式",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = {
                        editingEnv = ApiEnvironmentEntity(
                            name = "新 API 环境",
                            baseUrl = "",
                            authType = AuthType.BEARER.name,
                            isActive = true
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("env_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_item),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("新增环境")
                }
            }
        }

        items(environments, key = { it.id }) { env ->
            val authType = AuthType.fromString(env.authType)
            val defaultHeaders = remember(env.defaultHeadersJson) {
                KeyValueSerializer.fromJson(env.defaultHeadersJson)
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onActivateEnv(env) }
                    .testTag("env_card_${env.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = if (env.isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (env.isActive) 1.5.dp else 1.dp,
                    color = if (env.isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (env.isActive) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "当前激活环境",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = env.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = authType.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = env.baseUrl.ifBlank { "未填写 Base URL（点击编辑配置）" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = if (env.baseUrl.isBlank()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "全局头 ${defaultHeaders.count { it.enabled && it.key.isNotBlank() }} 项 · 超时 ${env.timeoutSeconds}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (env.lastCheckedAt != null) {
                            StatusBadge(
                                statusCode = env.lastStatusCode,
                                latencyMs = env.lastLatencyMs
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onTestEnv(env) },
                            enabled = !isTestingEnv && env.baseUrl.isNotBlank(),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            if (isTestingEnv) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("测试连接")
                            }
                        }
                        FilledTonalButton(
                            onClick = { editingEnv = env },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("env_edit_${env.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("编辑配置")
                        }
                        Spacer(Modifier.weight(1f))
                        if (environments.size > 1) {
                            IconButton(
                                onClick = { onDeleteEnv(env) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "绑定提示与快速体验",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "• 支持 https:// 线上域名，也支持 http:// 局域网或本机开发服务（如 http://192.168.1.10:8080 或模拟器宿主机 http://10.0.2.2:8080）。\n• 如需为你的特定业务接口生成专属页面，直接告诉我你的接口文档或字段格式即可定制。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onQuickFillDemoUrl,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("快速填入公共测试网关 (httpbin.org)")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    editingEnv?.let { target ->
        EnvironmentEditorDialog(
            initial = target,
            onDismiss = { editingEnv = null },
            onSave = { updated ->
                onSaveEnv(updated)
                editingEnv = null
            }
        )
    }
}

@Composable
private fun EnvironmentEditorDialog(
    initial: ApiEnvironmentEntity,
    onDismiss: () -> Unit,
    onSave: (ApiEnvironmentEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var authType by remember { mutableStateOf(AuthType.fromString(initial.authType)) }
    var authToken by remember { mutableStateOf(initial.authToken) }
    var apiKeyHeader by remember { mutableStateOf(initial.apiKeyHeaderName.ifBlank { "X-API-Key" }) }
    var timeoutSeconds by remember { mutableIntStateOf(initial.timeoutSeconds.coerceIn(5, 120)) }
    var headers by remember { mutableStateOf(KeyValueSerializer.fromJson(initial.defaultHeadersJson)) }
    var setActive by remember { mutableStateOf(initial.isActive) }
    var showSecret by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "新增 API 环境" else "编辑 API 环境") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("环境名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    placeholder = { Text("https://api.yourdomain.com") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("env_baseurl_input")
                )

                Text("鉴权方式", style = MaterialTheme.typography.titleSmall)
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
                                    AuthType.API_KEY -> "Key"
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
                        label = { Text("API Key Header 名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (authType != AuthType.NONE) {
                    OutlinedTextField(
                        value = authToken,
                        onValueChange = { authToken = it },
                        label = {
                            Text(
                                when (authType) {
                                    AuthType.BEARER -> "Bearer Token"
                                    AuthType.API_KEY -> "API Key 密钥"
                                    AuthType.BASIC -> "用户名:密码"
                                    AuthType.NONE -> ""
                                }
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showSecret = !showSecret }) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showSecret) "隐藏密钥" else "显示密钥"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column {
                    Text(
                        text = "请求超时：${timeoutSeconds} 秒",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = timeoutSeconds.toFloat(),
                        onValueChange = { timeoutSeconds = it.toInt() },
                        valueRange = 5f..90f
                    )
                }

                KeyValueEditor(
                    title = "全局默认请求头",
                    items = headers,
                    keyPlaceholder = "Header",
                    valuePlaceholder = "Value",
                    onItemsChange = { headers = it }
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = setActive, onCheckedChange = { setActive = it })
                    Text("设为当前激活环境", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim().ifBlank { "我的 API 环境" },
                            baseUrl = baseUrl.trim(),
                            authType = authType.name,
                            authToken = authToken.trim(),
                            apiKeyHeaderName = apiKeyHeader.trim().ifBlank { "X-API-Key" },
                            defaultHeadersJson = KeyValueSerializer.toJson(headers),
                            timeoutSeconds = timeoutSeconds,
                            isActive = setActive
                        )
                    )
                },
                modifier = Modifier.testTag("env_save_dialog_button")
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
