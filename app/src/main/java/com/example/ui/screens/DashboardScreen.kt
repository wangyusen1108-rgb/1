package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiEndpointEntity
import com.example.data.local.ApiEnvironmentEntity
import com.example.data.local.RequestHistoryEntity
import com.example.data.model.AuthType
import com.example.data.model.HttpMethod
import com.example.ui.components.MethodBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DashboardScreen(
    activeEnv: ApiEnvironmentEntity?,
    pinnedEndpoints: List<ApiEndpointEntity>,
    totalEndpointsCount: Int,
    recentHistory: List<RequestHistoryEntity>,
    runningEndpointIds: Set<Long>,
    isTestingEnv: Boolean,
    onTestEnv: (ApiEnvironmentEntity) -> Unit,
    onQuickFillDemoUrl: () -> Unit,
    onOpenEnvironments: () -> Unit,
    onOpenNewStudio: () -> Unit,
    onRunPinned: (ApiEndpointEntity) -> Unit,
    onInspectPinned: (ApiEndpointEntity) -> Unit,
    onEditInStudio: (ApiEndpointEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val avgLatency = recentHistory
        .map { it.latencyMs }
        .filter { it > 0 }
        .takeIf { it.isNotEmpty() }
        ?.average()
        ?.toLong()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Server Telemetry Card
        item {
            HeroEnvironmentCard(
                activeEnv = activeEnv,
                isTestingEnv = isTestingEnv,
                onTestEnv = { activeEnv?.let(onTestEnv) },
                onQuickFillDemoUrl = onQuickFillDemoUrl,
                onOpenEnvironments = onOpenEnvironments
            )
        }

        // Quick KPI Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "已保存接口",
                    value = totalEndpointsCount.toString(),
                    icon = Icons.Outlined.Dns,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "调用次数",
                    value = recentHistory.size.toString(),
                    icon = Icons.Outlined.Bolt,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "平均延迟",
                    value = avgLatency?.let { "${it}ms" } ?: "--",
                    icon = Icons.Outlined.Speed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section Header: Pinned Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "快捷接口工作台",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "一键触发常用接口并查看实时响应摘要",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenNewStudio,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_new_request_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("新调试")
                }
            }
        }

        if (pinnedEndpoints.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_endpoints),
                            contentDescription = stringResource(R.string.cd_empty_endpoints),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Text(
                            text = "尚未置顶任何快捷接口",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "在调试台或接口集中开启「置顶到工作台」，即可在这里一键调用你的 API。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenNewStudio,
                            modifier = Modifier.testTag("empty_open_studio_button")
                        ) {
                            Text("前往调试台添加接口")
                        }
                    }
                }
            }
        } else {
            items(pinnedEndpoints, key = { it.id }) { endpoint ->
                PinnedEndpointCard(
                    endpoint = endpoint,
                    baseUrl = activeEnv?.baseUrl.orEmpty(),
                    isRunning = runningEndpointIds.contains(endpoint.id),
                    onRun = { onRunPinned(endpoint) },
                    onInspect = { onInspectPinned(endpoint) },
                    onEdit = { onEditInStudio(endpoint) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroEnvironmentCard(
    activeEnv: ApiEnvironmentEntity?,
    isTestingEnv: Boolean,
    onTestEnv: () -> Unit,
    onQuickFillDemoUrl: () -> Unit,
    onOpenEnvironments: () -> Unit
) {
    val hasBaseUrl = !activeEnv?.baseUrl.isNullOrBlank()
    val authLabel = AuthType.fromString(activeEnv?.authType ?: "NONE").displayName

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_api_hero_banner),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD90B1120),
                            Color(0xEE0F172A)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (hasBaseUrl) EmeraldOk else Color(0xFFF59E0B))
                    )
                    Text(
                        text = activeEnv?.name ?: "未选择环境",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = authLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (hasBaseUrl) {
                Text(
                    text = activeEnv?.baseUrl.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color(0xFFCBD5E1)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onTestEnv,
                        enabled = !isTestingEnv,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanBright,
                            contentColor = Color(0xFF042F3D)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_test_connection_button")
                    ) {
                        if (isTestingEnv) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF042F3D)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("测试中...")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("连通性测试")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenEnvironments,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_manage_env_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("切换/配置")
                    }
                }

                if (activeEnv?.lastCheckedAt != null) {
                    StatusBadge(
                        statusCode = activeEnv.lastStatusCode,
                        statusMessage = if (activeEnv.lastStatusCode != null) "上次检测在线" else "上次检测失败",
                        latencyMs = activeEnv.lastLatencyMs
                    )
                }
            } else {
                Text(
                    text = "尚未绑定你的 API Base URL。立即配置你的服务器地址与鉴权密钥，或先用公共测试网关体验真实请求。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenEnvironments,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanBright,
                            contentColor = Color(0xFF042F3D)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("hero_setup_api_button")
                    ) {
                        Text("配置我的 API")
                    }
                    OutlinedButton(
                        onClick = onQuickFillDemoUrl,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_demo_gateway_button")
                    ) {
                        Text("填入测试网关")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PinnedEndpointCard(
    endpoint: ApiEndpointEntity,
    baseUrl: String,
    isRunning: Boolean,
    onRun: () -> Unit,
    onInspect: () -> Unit,
    onEdit: () -> Unit
) {
    val method = HttpMethod.fromString(endpoint.method)
    val previewUrl = if (endpoint.path.startsWith("http")) {
        endpoint.path
    } else if (baseUrl.isNotBlank()) {
        "${baseUrl.trimEnd('/')}/${endpoint.path.trimStart('/')}"
    } else {
        endpoint.path.ifBlank { "/" }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .testTag("pinned_card_${endpoint.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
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
                    MethodBadge(method = method)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = endpoint.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = stringResource(R.string.cd_toggle_pin),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = previewUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_pinned_${endpoint.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "在调试台编辑",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onRun,
                        enabled = !isRunning,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("run_pinned_${endpoint.id}")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = stringResource(R.string.cd_send_request),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("运行")
                        }
                    }
                }
            }

            if (endpoint.description.isNotBlank()) {
                Text(
                    text = endpoint.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(visible = endpoint.lastRunAt != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(
                        statusCode = endpoint.lastStatusCode,
                        statusMessage = if (endpoint.lastStatusCode != null) "最近响应" else "最近异常",
                        latencyMs = endpoint.lastLatencyMs
                    )
                    if (!endpoint.lastResponseSnippet.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = endpoint.lastResponseSnippet,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
