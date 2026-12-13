package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ApiResponseResult
import com.example.data.model.HttpMethod
import com.example.data.model.KeyValuePair
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoCore
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.JsonBoolDark
import com.example.ui.theme.JsonBoolLight
import com.example.ui.theme.JsonKeyDark
import com.example.ui.theme.JsonKeyLight
import com.example.ui.theme.JsonNumberDark
import com.example.ui.theme.JsonNumberLight
import com.example.ui.theme.JsonStringDark
import com.example.ui.theme.JsonStringLight
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPatch

fun methodColor(method: HttpMethod): Color = when (method) {
    HttpMethod.GET -> EmeraldOk
    HttpMethod.POST -> CyanPulse
    HttpMethod.PUT -> AmberWarn
    HttpMethod.PATCH -> VioletPatch
    HttpMethod.DELETE -> RoseError
}

fun statusColor(code: Int?): Color = when {
    code == null -> RoseError
    code in 200..299 -> EmeraldOk
    code in 300..399 -> IndigoCore
    code in 400..499 -> AmberWarn
    else -> RoseError
}

@Composable
fun MethodBadge(
    method: HttpMethod,
    modifier: Modifier = Modifier
) {
    val accent = methodColor(method)
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = method.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StatusBadge(
    statusCode: Int?,
    statusMessage: String = "",
    latencyMs: Long? = null,
    modifier: Modifier = Modifier
) {
    val color = statusColor(statusCode)
    val label = buildString {
        if (statusCode != null) {
            append(statusCode)
            if (statusMessage.isNotBlank()) append(" $statusMessage")
        } else {
            append(statusMessage.ifBlank { "失败" })
        }
        if (latencyMs != null && latencyMs > 0) {
            append(" · ${latencyMs}ms")
        }
    }
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(999.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = color,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KeyValueEditor(
    title: String,
    items: List<KeyValuePair>,
    keyPlaceholder: String,
    valuePlaceholder: String,
    onItemsChange: (List<KeyValuePair>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedButton(
                onClick = { onItemsChange(items + KeyValuePair()) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_kv_${title}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add_item),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("添加字段")
            }
        }

        if (items.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "暂无配置项，点击右上角「添加字段」新增。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            items.forEachIndexed { index, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(
                        checked = pair.enabled,
                        onCheckedChange = { checked ->
                            onItemsChange(
                                items.toMutableList().also {
                                    it[index] = pair.copy(enabled = checked)
                                }
                            )
                        }
                    )
                    OutlinedTextField(
                        value = pair.key,
                        onValueChange = { newKey ->
                            onItemsChange(
                                items.toMutableList().also {
                                    it[index] = pair.copy(key = newKey)
                                }
                            )
                        },
                        placeholder = { Text(keyPlaceholder, maxLines = 1) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pair.value,
                        onValueChange = { newValue ->
                            onItemsChange(
                                items.toMutableList().also {
                                    it[index] = pair.copy(value = newValue)
                                }
                            )
                        },
                        placeholder = { Text(valuePlaceholder, maxLines = 1) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier.weight(1.1f)
                    )
                    IconButton(
                        onClick = {
                            onItemsChange(items.toMutableList().also { it.removeAt(index) })
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JsonSyntaxViewer(
    text: String,
    modifier: Modifier = Modifier,
    maxHeightDp: Int = 340
) {
    val isDark = isSystemInDarkTheme()
    val keyColor = if (isDark) JsonKeyDark else JsonKeyLight
    val stringColor = if (isDark) JsonStringDark else JsonStringLight
    val numberColor = if (isDark) JsonNumberDark else JsonNumberLight
    val boolColor = if (isDark) JsonBoolDark else JsonBoolLight
    val defaultColor = MaterialTheme.colorScheme.onSurface

    val highlighted = remember(text, isDark) {
        highlightJson(text, keyColor, stringColor, numberColor, boolColor, defaultColor)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        SelectionContainer {
            Text(
                text = highlighted,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            )
        }
    }
}

private fun highlightJson(
    input: String,
    keyColor: Color,
    stringColor: Color,
    numberColor: Color,
    boolColor: Color,
    defaultColor: Color
): AnnotatedString {
    val display = if (input.length > 24_000) input.take(24_000) + "\n... [内容过长，已截断语法高亮]" else input
    return buildAnnotatedString {
        append(display)
        addStyle(SpanStyle(color = defaultColor), 0, display.length)

        // JSON keys: "key":
        val keyRegex = Regex("\"([^\"\\\\]|\\\\.)*\"(?=\\s*:)")
        keyRegex.findAll(display).forEach { match ->
            addStyle(SpanStyle(color = keyColor, fontWeight = FontWeight.Medium), match.range.first, match.range.last + 1)
        }

        // String values: : "value" or array items
        val strRegex = Regex("(?<=:\\s{0,6})\"([^\"\\\\]|\\\\.)*\"|(?<=\\[\\s{0,6})\"([^\"\\\\]|\\\\.)*\"")
        strRegex.findAll(display).forEach { match ->
            addStyle(SpanStyle(color = stringColor), match.range.first, match.range.last + 1)
        }

        // Booleans and null
        val boolRegex = Regex("\\b(true|false|null)\\b")
        boolRegex.findAll(display).forEach { match ->
            addStyle(SpanStyle(color = boolColor, fontWeight = FontWeight.SemiBold), match.range.first, match.range.last + 1)
        }

        // Numbers
        val numRegex = Regex("(?<=[:\\[,\\s])-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?(?=[,\\s\\]}]|$)")
        numRegex.findAll(display).forEach { match ->
            addStyle(SpanStyle(color = numberColor), match.range.first, match.range.last + 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResponseInspectorSheet(
    title: String,
    result: ApiResponseResult,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = result.resolvedUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(result.responseBody.ifBlank { result.errorMessage.orEmpty() }))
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
                    statusCode = result.statusCode,
                    statusMessage = result.statusMessage,
                    latencyMs = result.latencyMs
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = formatBytes(result.responseSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!result.errorMessage.isNullOrBlank() && result.responseBody.isBlank()) {
                Surface(
                    color = RoseError.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoseError,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("响应体 Body") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("响应头 (${result.responseHeaders.size})") }
                )
            }

            if (selectedTab == 0) {
                if (result.responseBody.isBlank()) {
                    Text(
                        text = "（无响应体内容）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    JsonSyntaxViewer(text = result.responseBody)
                }
            } else {
                if (result.responseHeaders.isEmpty()) {
                    Text(
                        text = "（无响应头）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.responseHeaders.forEach { (k, v) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = k,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = v,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface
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

fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "${bytes} B"
    bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
    else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
}
