package com.bugenzhao.mnga.ui.screens.misc

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bugenzhao.mnga.App
import com.bugenzhao.mnga.BuildConfig
import com.bugenzhao.mnga.model.UpdateModel
import com.bugenzhao.mnga.model.UpdateState
import com.bugenzhao.mnga.ui.coui.AppScaffold
import com.bugenzhao.mnga.ui.coui.AppTopAppBar
import com.bugenzhao.mnga.ui.nav.Navigator
import com.bugenzhao.mnga.util.L

/**
 * 检查更新页面（设置 → 检查更新）。
 *
 * 参考 NetMusic 的实现：进入页面即自动检查，把「当前版本 / 发现新版本 /
 * 更新内容 / 下载进度 / 安装」都摊在一张可滚动的页面里，而不是用弹窗。
 * 这样既和 NetMusic 的体验一致，也彻底避开了 COUI Dialog 在两个页面各挂
 * 一份时同时弹出导致的崩溃。
 *
 * [App.update] 是 app 作用域单例，下载在页面退出后仍会继续，回来进度还在。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(navigator: Navigator) {
    val context = LocalContext.current
    val model = App.update
    val state by model.state.collectAsState()

    // 进入页面时自动检查一次；已在检查/下载中则沿用当前进度，不打断。
    LaunchedEffect(Unit) {
        if (model.state.value is UpdateState.Idle) model.check()
    }

    BackHandler { navigator.pop() }

    fun bytes(value: Long): String = Formatter.formatShortFileSize(context, value)

    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = { Text(L.str(context, "Check for Updates")) },
                navigationIcon = {
                    IconButton(onClick = { navigator.pop() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 版本状态卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InfoRow("当前版本", "v${BuildConfig.VERSION_NAME}")

                    when (val current = state) {
                        is UpdateState.Idle, is UpdateState.Checking -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                "  正在检查…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        is UpdateState.UpToDate -> Text(
                            "已是最新版本",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        is UpdateState.Available -> Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "发现新版本 v${current.release.version}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            val meta = buildList {
                                if (current.release.apkSize > 0) add(bytes(current.release.apkSize))
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UpdateState.Downloading -> Text(
                            "正在下载 ${((current.fraction ?: 0f) * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        is UpdateState.Downloaded -> Text(
                            "新版本 v${current.release.version} 已下载完成",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        is UpdateState.NeedsInstallPermission -> Text(
                            "需要先允许安装未知应用",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        is UpdateState.Failed -> Text(
                            current.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // 更新内容：直接摊在页面里（release body 是纯文本）， NetMusic 同款。
            val notesRelease = when (val current = state) {
                is UpdateState.Available -> current.release
                is UpdateState.Downloading -> current.release
                is UpdateState.Downloaded -> current.release
                is UpdateState.NeedsInstallPermission -> current.release
                is UpdateState.Failed -> current.release
                else -> null
            }
            if (notesRelease != null && notesRelease.notes.isNotBlank()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "更新内容",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            notesRelease.notes.take(2000),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 下载进度
            val progress = state as? UpdateState.Downloading
            if (progress != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val fraction = progress.fraction
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        Text(
                            buildString {
                                append("${((fraction ?: 0f) * 100).toInt()}%  ·  ")
                                append("${bytes(progress.downloaded)} / ${bytes(progress.total)}")
                                if (progress.source.isNotBlank()) {
                                    append("  ·  来源 ${progress.source}")
                                }
                                if (progress.resumed) append("  ·  接着上次继续")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 主操作按钮
            when (val current = state) {
                is UpdateState.Downloaded -> Button(
                    onClick = {
                        if (!model.canInstall()) model.openInstallPermissionSettings()
                        else model.install(current.release, current.file)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("安装新版本") }

                is UpdateState.NeedsInstallPermission -> Button(
                    onClick = {
                        if (!model.canInstall()) model.openInstallPermissionSettings()
                        else model.install(current.release, current.file)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("安装新版本") }

                is UpdateState.Available -> Button(
                    onClick = {
                        if (model.canInstall()) model.download(current.release)
                        else model.openInstallPermissionSettings()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                    Text("  下载 v${current.release.version}")
                }

                else -> {}
            }

            OutlinedButton(
                onClick = { model.check(force = true) },
                enabled = !model.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text("  重新检查")
            }

            Text(
                "本更新来自项目的 GitHub Releases。首次安装需在系统设置里允许「安装未知应用」，最后一步的安装确认需要你手动点按。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
