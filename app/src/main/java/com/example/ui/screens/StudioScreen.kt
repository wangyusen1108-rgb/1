package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiEnvironmentEntity
import com.example.data.model.AuthType
import com.example.data.model.HttpMethod
import com.example.data.model.JsonFormatter
import com.example.data.model.KeyValuePair
import com.example.ui.components.JsonSyntaxViewer
import com.example.ui.components.KeyValueEditor
import com.example.ui.components.MethodBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatBytes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.StudioUiState

@Composable
fun StudioScreen(
    state: StudioUiState,
    activeEnv: ApiEnvironmentEntity?,
    resolvedPreviewUrl: String,
    onMethodChange: (HttpMethod) -> Unit,
    onPathChange: (String) -> Unit,
    onQueryParamsChange: (List<KeyValuePair>) -> Unit,
    onHeadersChange: (List<KeyValuePair>) -> Unit,
    onBodyChange: (String) -> Unit,
    onFormatBody: () -> Unit,
    onAuthOverrideChange: (Boolean, AuthType, String, String) -> Unit,
    onSendRequest: () -> Unit,
    onSaveEndpoint: (name: String, description: String, group: String, pin: Boolean, saveAsNew: Boolean) -> Unit,
    onResetNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var requestSectionTab by remember { mutableIntStateOf(0) }
    var responseSectionTab by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row with New / Save actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.name.isNotBlank()) state.name else "API 调试台",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "当前环境：${activeEnv?.name ?: "无"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = onResetNew,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("新建")
                    }
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("studio_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = stringResource(R.string.cd_save_endpoint),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("保存")
                    }
                }
            }
        }

        // URL & Method Bar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box {
                            Surface(
                                onClick = { methodMenuExpanded = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("studio_method_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MethodBadge(method = state.method)
                                    Icon(
                                        imageVector = Icons.Outlined.ExpandMore,
                                        contentDescription = "选择请求方法",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = methodMenuExpanded,
                                onDismissRequest = { methodMenuExpanded = false }
                            ) {
                                HttpMethod.entries.forEach { method ->
                                    DropdownMenuItem(
                                        text = { MethodBadge(method = method) },
                                        onClick = {
                                            onMethodChange(method)
                                            methodMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.pathOrUrl,
                            onValueChange = onPathChange,
                            placeholder = { Text("/v1/users 或 https://...") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_path_input")
                        )
                    }

                    Text(
                        text = "实际地址：$resolvedPreviewUrl",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Button(
                        onClick = onSendRequest,
                        enabled = !state.isSending,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_send_button")
                    ) {
                        if (state.isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("请求发送中...")
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = stringResource(R.string.cd_send_request),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("发送请求")
                        }
                    }
                }
            }
        }

        // Request Config Tabs
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        "Params (${state.queryParams.count { it.enabled && it.key.isNotBlank() }})",
                        "Headers (${state.headers.count { it.enabled && it.key.isNotBlank() }})",
                        "Body",
                        "Auth"
                    )
                    TabRow(selectedTabIndex = requestSectionTab) {
                        tabs.forEachIndexed { idx, label ->
                            Tab(
                                selected = requestSectionTab == idx,
                                onClick = { requestSectionTab = idx },
                                text = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(14.dp)) {
                        when (requestSectionTab) {
                            0 -> KeyValueEditor(
                                title = "Query 查询参数",
                                items = state.queryParams,
                                keyPlaceholder = "参数名",
                                valuePlaceholder = "参数值",
                                onItemsChange = onQueryParamsChange
                            )
                            1 -> KeyValueEditor(
                                title = "自定义请求头",
                                items = state.headers,
                                keyPlaceholder = "Header 键",
                                valuePlaceholder = "Header 值",
                                onItemsChange = onHeadersChange
                            )
                            2 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (state.method.supportsBody) "JSON 请求体" else "${state.method.label} 通常无需请求体",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        TextButton(onClick = onFormatBody) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixHigh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("格式化 JSON")
                                        }
                                    }
                                    val isValid = JsonFormatter.isValidJson(state.bodyJson)
                                    OutlinedTextField(
                                        value = state.bodyJson,
                                        onValueChange = onBodyChange,
                                        placeholder = { Text("{\n  \"key\": \"value\"\n}") },
                                        minLines = 5,
                                        maxLines = 10,
                                        isError = !isValid,
                                        supportingText = if (!isValid) {
                                            { Text("JSON 格式可能有误，仍可作为纯文本发送") }
                                        } else null,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_body_input")
                                    )
                                }
                            }
                            3 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("覆盖全局环境鉴权", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = if (state.overrideAuth) "当前使用本接口独立鉴权" else "默认继承当前环境的鉴权配置",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = state.overrideAuth,
                                            onCheckedChange = {
                                                onAuthOverrideChange(it, state.authType, state.authToken, state.apiKeyHeaderName)
                                            }
                                        )
                                    }
                                    if (state.overrideAuth) {
                                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                            AuthType.entries.forEachIndexed { index, type ->
                                                SegmentedButton(
                                                    selected = state.authType == type,
                                                    onClick = {
                                                        onAuthOverrideChange(true, type, state.authToken, state.apiKeyHeaderName)
                                                    },
                                                    shape = SegmentedButtonDefaults.itemShape(
                                                        index = index,
                                                        count = AuthType.entries.size
                                                    )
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
                                        if (state.authType == AuthType.API_KEY) {
                                            OutlinedTextField(
                                                value = state.apiKeyHeaderName,
                                                onValueChange = {
                                                    onAuthOverrideChange(true, state.authType, state.authToken, it)
                                                },
                                                label = { Text("Header 名称") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (state.authType != AuthType.NONE) {
                                            OutlinedTextField(
                                                value = state.authToken,
                                                onValueChange = {
                                                    onAuthOverrideChange(true, state.authType, it, state.apiKeyHeaderName)
                                                },
                                                label = {
                                                    Text(
                                                        when (state.authType) {
                                                            AuthType.BEARER -> "Bearer Token"
                                                            AuthType.API_KEY -> "API Key 值"
                                                            AuthType.BASIC -> "用户名:密码"
                                                            AuthType.NONE -> ""
                                                        }
                                                    )
                                                },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Response Panel
        state.response?.let { resp ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("响应结果", style = MaterialTheme.typography.titleMedium)
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(resp.responseBody.ifBlank { resp.errorMessage.orEmpty() }))
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_response)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                statusCode = resp.statusCode,
                                statusMessage = resp.statusMessage,
                                latencyMs = resp.latencyMs
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = formatBytes(resp.responseSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (!resp.errorMessage.isNullOrBlank() && resp.responseBody.isBlank()) {
                            Surface(
                                color = RoseError.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = resp.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoseError,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        HorizontalDivider()

                        TabRow(selectedTabIndex = responseSectionTab) {
                            Tab(
                                selected = responseSectionTab == 0,
                                onClick = { responseSectionTab = 0 },
                                text = { Text("Body") }
                            )
                            Tab(
                                selected = responseSectionTab == 1,
                                onClick = { responseSectionTab = 1 },
                                text = { Text("Headers (${resp.responseHeaders.size})") }
                            )
                        }

                        if (responseSectionTab == 0) {
                            if (resp.responseBody.isBlank()) {
                                Text(
                                    text = "（空响应体）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                JsonSyntaxViewer(text = resp.responseBody)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                resp.responseHeaders.forEach { (k, v) ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = k,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = v,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSaveDialog) {
        SaveEndpointDialog(
            initialName = state.name.ifBlank { state.pathOrUrl.trimStart('/').ifBlank { "我的接口" } },
            initialDescription = state.description,
            initialGroup = state.groupName.ifBlank { "默认分组" },
            initialPinned = state.isPinned,
            isEditingExisting = state.editingEndpointId != null,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, desc, group, pin, saveAsNew ->
                onSaveEndpoint(name, desc, group, pin, saveAsNew)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun SaveEndpointDialog(
    initialName: String,
    initialDescription: String,
    initialGroup: String,
    initialPinned: Boolean,
    isEditingExisting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Boolean, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var group by remember { mutableStateOf(initialGroup) }
    var pin by remember { mutableStateOf(initialPinned) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditingExisting) "更新接口配置" else "保存到接口集") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("接口名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text("所属分组") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("备注说明（可选）") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = pin, onCheckedChange = { pin = it })
                    Text("置顶到工作台快捷卡片", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEditingExisting) {
                    TextButton(onClick = { onConfirm(name, description, group, pin, true) }) {
                        Text("另存为新接口")
                    }
                }
                Button(onClick = { onConfirm(name, description, group, pin, false) }) {
                    Text("保存")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
