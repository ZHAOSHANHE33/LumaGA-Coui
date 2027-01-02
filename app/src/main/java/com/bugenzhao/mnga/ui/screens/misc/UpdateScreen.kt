package com.bugenzhao.mnga.ui.screens.misc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bugenzhao.mnga.App
import com.bugenzhao.mnga.BuildConfig
import com.bugenzhao.mnga.model.UpdateState
import com.bugenzhao.mnga.ui.coui.AppScaffold
import com.bugenzhao.mnga.ui.coui.AppTopAppBar
import com.bugenzhao.mnga.ui.nav.Navigator
import com.bugenzhao.mnga.util.L
import java.util.Locale

/**
 * 软件更新页。
 *
 * 布局对齐 md3music 的更新页（也是 PUI 安装器 OTA 页的样式）：
 * 顶部一张渐变横幅卡片，下面是版本信息卡、更新日志卡，底部固定三颗圆形动作
 * —— 检查更新 / 下载（或安装）/ GitHub。下载中在日志卡下方显示进度条，
 * 带下载速度。
 *
 * [App.update] 是 app 作用域单例，下载在页面退出后仍会继续，回来进度还在。
 */
@Composable
fun UpdateScreen(navigator: Navigator) {
    val context = LocalContext.current
    val model = App.update
    val state by model.state.collectAsState()

    // 进入页面时自动检查一次；已在检查/下载中则沿用当前进度，不打断。
    LaunchedEffect(Unit) {
        if (model.state.value is UpdateState.Idle) model.check()
    }

    // 从系统「安装未知应用」设置页授权返回时，自动继续拉起安装器，不用再手点一次。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, model) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) model.resumeInstallIfNeeded()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler { navigator.pop() }

    // 页面里能拿到的 ReleaseInfo（决定「最新版本」与「更新日志」显示什么）。
    val release = when (val s = state) {
        is UpdateState.Available -> s.release
        is UpdateState.Downloading -> s.release
        is UpdateState.Downloaded -> s.release
        is UpdateState.NeedsInstallPermission -> s.release
        is UpdateState.UpToDate -> s.release
        is UpdateState.Failed -> s.release
        else -> null
    }
    val hasUpdate = state is UpdateState.Available ||
        state is UpdateState.Downloading ||
        state is UpdateState.Downloaded ||
        state is UpdateState.NeedsInstallPermission

    val statusText = when (state) {
        is UpdateState.Idle, is UpdateState.Checking -> "检查中…"
        is UpdateState.UpToDate -> "已是最新"
        is UpdateState.Available -> "发现新版本"
        is UpdateState.Downloading -> "下载中"
        is UpdateState.Downloaded -> "已下载，待安装"
        is UpdateState.NeedsInstallPermission -> "需要安装权限"
        // 区分「查不到新版本」和「下载/安装出错」：带 release 的失败发生在下载阶段。
        is UpdateState.Failed -> if ((state as UpdateState.Failed).release != null) "下载失败" else "检查失败"
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val downloading = state as? UpdateState.Downloading

    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = { Text("软件更新") },
                navigationIcon = {
                    IconButton(onClick = { navigator.pop() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                UpdateBanner(dark = dark)

                InfoCard(
                    current = "v${BuildConfig.VERSION_NAME}",
                    latest = release?.version?.let { "v$it" },
                    status = statusText,
                )

                val notes = release?.notes.orEmpty()
                if (notes.isNotBlank()) {
                    NotesCard(
                        title = if (hasUpdate) "更新日志" else "当前版本日志",
                        notes = notes,
                    )
                }

                if (state is UpdateState.Failed) {
                    Text(
                        (state as UpdateState.Failed).message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                // 下载进度：进度条 + 已下/总量 + 下载速度
                if (downloading != null) {
                    DownloadProgress(downloading)
                }

                if (state is UpdateState.NeedsInstallPermission) {
                    Text(
                        "安装包已下载并校验通过。请在系统设置里允许 LumaGA「安装未知应用」，授权后返回此页会自动拉起安装；也可以点下方「安装更新」重试。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                Text(
                    "本更新来自项目的 GitHub Releases。首次安装需在系统设置里允许「安装未知应用」，最后一步的安装确认需要你手动点按。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // 底部三颗圆形动作：检查更新 / 下载或安装 / GitHub
            UpdateActions(
                checking = state is UpdateState.Checking || state is UpdateState.Idle,
                downloading = downloading,
                canDownload = state is UpdateState.Available,
                canInstall = state is UpdateState.Downloaded || state is UpdateState.NeedsInstallPermission,
                busy = model.isBusy,
                onCheck = { model.check(force = true) },
                onDownload = {
                    // 先下载再谈权限：安装权限到安装那一步再引导，别让用户还没下包就被踢去设置页。
                    val r = (state as? UpdateState.Available)?.release ?: return@UpdateActions
                    model.download(r)
                },
                onInstall = {
                    val pending = when (val s = state) {
                        is UpdateState.Downloaded -> s.release to s.file
                        is UpdateState.NeedsInstallPermission -> s.release to s.file
                        else -> return@UpdateActions
                    }
                    if (model.canInstall()) {
                        model.install(pending.first, pending.second)
                    } else {
                        // install() 发现没权限会切到 NeedsInstallPermission（授权返回后好自动续装），
                        // 随后直接带用户去系统设置页开启。
                        model.install(pending.first, pending.second)
                        model.openInstallPermissionSettings()
                    }
                },
                onGitHub = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://github.com/ZHAOSHANHE33/LumaGA-Coui"),
                            ),
                        )
                    }
                },
            )
        }
    }
}

/** 顶部渐变横幅：应用名放在左下角，和 md3music 的更新页一致。 */
@Composable
private fun UpdateBanner(dark: Boolean) {
    val colors = if (dark) {
        listOf(Color(0xFF273B63), Color(0xFF35548A), MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    } else {
        listOf(Color(0xFFEDF6E2), Color(0xFFD8EDCB), Color(0xFFC4E2B7))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(2f)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors)),
    ) {
        Text(
            "LumaGA COUI",
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 18.dp),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (dark) Color.White else Color(0xFF22262B),
        )
    }
}

/** 版本信息卡：当前版本 / 最新版本 / 状态。 */
@Composable
private fun InfoCard(current: String, latest: String?, status: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 18.dp),
    ) {
        InfoRow("当前版本", current)
        if (latest != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
            InfoRow("最新版本", latest)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
        InfoRow("状态", status)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NotesCard(title: String, notes: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            notes.trim().take(2000).ifEmpty { "该版本没有填写更新说明" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 下载进度：源 + 百分比 + 进度条 + 已下/总量 + 速度。 */
@Composable
private fun DownloadProgress(s: UpdateState.Downloading) {
    val fraction = s.fraction
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (s.source.isNotBlank()) "下载源：${s.source}" else "正在下载",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${((fraction ?: 0f) * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        if (fraction != null) {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        val detail = buildString {
            if (s.downloaded > 0) {
                append("${formatBytes(s.downloaded)} / ${formatBytes(s.total)}")
            }
            if (s.speed > 0) {
                if (isNotEmpty()) append(" · ")
                append(formatSpeed(s.speed))
            }
        }
        if (detail.isNotEmpty()) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 底部三颗圆形动作：检查更新 / 下载（或安装）/ GitHub。 */
@Composable
private fun UpdateActions(
    checking: Boolean,
    downloading: UpdateState.Downloading?,
    canDownload: Boolean,
    canInstall: Boolean,
    busy: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onGitHub: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleAction(
            label = if (checking) "检查中…" else "检查更新",
            icon = Icons.Filled.Refresh,
            filled = true,
            enabled = !busy,
            onClick = onCheck,
        )
        Spacer(Modifier.width(36.dp))
        when {
            downloading != null -> CircleAction(
                label = if (downloading.downloaded > 0) {
                    "${((downloading.fraction ?: 0f) * 100).toInt()}%"
                } else {
                    "连接中"
                },
                icon = Icons.Filled.Download,
                filled = true,
                enabled = false,
                onClick = {},
            )
            canInstall -> CircleAction(
                label = "安装更新",
                icon = Icons.Filled.SystemUpdate,
                filled = true,
                enabled = true,
                onClick = onInstall,
            )
            else -> CircleAction(
                label = "下载更新",
                icon = Icons.Filled.Download,
                filled = false,
                enabled = canDownload,
                onClick = onDownload,
            )
        }
        Spacer(Modifier.width(36.dp))
        CircleAction(
            label = "GitHub",
            icon = Icons.Outlined.Code,
            filled = false,
            enabled = true,
            onClick = onGitHub,
        )
    }
}

@Composable
private fun CircleAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = when {
        !enabled -> scheme.surfaceContainerHighest.copy(alpha = 0.55f)
        filled -> scheme.primary.copy(alpha = 0.22f)
        else -> scheme.surfaceContainerLow.copy(alpha = 0.75f)
    }
    val tint = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
        filled -> scheme.primary
        else -> scheme.onSurface
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(bg)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant,
        )
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%d KB", bytes / 1024L)
    else -> "$bytes B"
}

private fun formatSpeed(bps: Long): String = when {
    bps >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB/s", bps / (1024.0 * 1024.0))
    bps >= 1024L -> String.format(Locale.US, "%d KB/s", bps / 1024L)
    else -> "$bps B/s"
}

/** 判断当前是否深色：用背景色亮度。 */
private fun Color.luminance(): Float =
    0.2126f * red + 0.7152f * green + 0.0722f * blue
