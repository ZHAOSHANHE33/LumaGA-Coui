package com.bugenzhao.mnga.ui.screens.misc

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bugenzhao.mnga.App
import com.bugenzhao.mnga.model.UpdateModel
import com.bugenzhao.mnga.model.UpdateState
import com.bugenzhao.mnga.ui.components.GroupedRow
import com.bugenzhao.mnga.ui.components.RowChevron
import com.bugenzhao.mnga.ui.coui.AppDialog
import com.bugenzhao.mnga.util.AppUpdate
import com.bugenzhao.mnga.util.L
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle

/**
 * The "Check for Updates" row. Tapping it starts a check; [UpdateFlowDialogs]
 * renders whatever comes back. Shared by the settings sheet and the about page
 * so both drive the one app-scoped [UpdateModel].
 */
@Composable
fun CheckForUpdatesRow() {
    val context = LocalContext.current
    val model = App.update
    val state by model.state.collectAsState()

    // The subtitle carries the flow's state, so the row alone tells the user
    // where the check stands without opening a dialog.
    val subtitle = when (val current = state) {
        is UpdateState.Downloading -> "${((current.fraction ?: 0f) * 100).toInt()}%"
        is UpdateState.Available -> "${AppUpdate.currentVersion}  →  ${current.release.version}"
        else -> AppUpdate.currentVersion
    }

    GroupedRow(
        onClick = { if (!model.isBusy) model.check() },
        title = L.str(context, "Check for Updates"),
        subtitle = subtitle,
        trailing = {
            // A check in flight replaces the chevron rather than adding to it.
            if (state is UpdateState.Checking) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                RowChevron()
            }
        },
    )
}

/**
 * Hosts every dialog of the update flow. Mount it once per screen that offers
 * [CheckForUpdatesRow]; it draws nothing while the flow is idle.
 *
 * 弹窗改用 COUI 的 [AppDialog]：底部升起的平滑圆角卡片，主操作带强调色。内容区
 * 仍由各分支自己组合，因为"有新版本"和"下载中"需要放滚动说明与进度条，COUI 的
 * 纯文本 message 槽装不下。
 */
@Composable
fun UpdateFlowDialogs() {
    val context = LocalContext.current
    val model = App.update
    val state by model.state.collectAsState()

    fun bytes(value: Long): String = Formatter.formatShortFileSize(context, value)

    when (val current = state) {
        is UpdateState.Idle, is UpdateState.Checking -> {}

        is UpdateState.UpToDate ->
            AppDialog(
                onDismissRequest = { model.reset() },
                title = L.str(context, "You're up to date"),
                message = "LumaGA ${current.version}",
                confirmAction = CouiDialogAction(
                    text = L.str(context, "OK"),
                    onClick = { model.reset() },
                    style = CouiDialogActionStyle.Primary,
                ),
            )

        is UpdateState.Available ->
            AppDialog(
                onDismissRequest = { model.reset() },
                title = L.str(context, "New Version Available"),
                confirmAction = CouiDialogAction(
                    text = L.str(context, "Download & Install"),
                    onClick = { model.download(current.release) },
                    style = CouiDialogActionStyle.Primary,
                ),
                dismissAction = CouiDialogAction(
                    text = L.str(context, "Later"),
                    onClick = { model.reset() },
                ),
            ) {
                Column(
                    Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${current.release.version}  ←  ${AppUpdate.currentVersion}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (current.release.notes.isNotBlank()) {
                        Text(
                            current.release.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (current.release.apkSize > 0) {
                        Text(
                            bytes(current.release.apkSize),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

        is UpdateState.Downloading ->
            AppDialog(
                // Only the explicit Cancel action aborts the download.
                onDismissRequest = {},
                title = L.str(context, "Downloading Update"),
                confirmAction = CouiDialogAction(
                    text = L.str(context, "Cancel"),
                    onClick = { model.reset() },
                ),
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val fraction = current.fraction
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            buildString {
                                append("${(fraction * 100).toInt()}%  ·  ")
                                append("${bytes(current.downloaded)} / ${bytes(current.total)}")
                                if (current.source.isNotBlank()) {
                                    append("  ·  ")
                                    append(current.source)
                                }
                                if (current.resumed) append("  ·  续传中")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(
                            bytes(current.downloaded),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

        is UpdateState.Downloaded ->
            AppDialog(
                onDismissRequest = { model.reset() },
                title = L.str(context, "Download Complete"),
                message = "LumaGA ${current.release.version}",
                confirmAction = CouiDialogAction(
                    text = L.str(context, "Install"),
                    onClick = { model.install(current.release, current.file) },
                    style = CouiDialogActionStyle.Primary,
                ),
                dismissAction = CouiDialogAction(
                    text = L.str(context, "Later"),
                    onClick = { model.reset() },
                ),
            )

        is UpdateState.NeedsInstallPermission ->
            AppDialog(
                onDismissRequest = { model.reset() },
                title = L.str(context, "Permission Required"),
                message = L.str(context, "Allow LumaGA to install apps, then tap Install again."),
                confirmAction = CouiDialogAction(
                    text = L.str(context, "Open Settings"),
                    onClick = { model.openInstallPermissionSettings() },
                    style = CouiDialogActionStyle.Primary,
                ),
                dismissAction = CouiDialogAction(
                    text = L.str(context, "Install"),
                    onClick = { model.install(current.release, current.file) },
                ),
            )

        is UpdateState.Failed -> {
            val release = current.release
            val noAsset = current.message == UpdateModel.NO_ASSET
            AppDialog(
                onDismissRequest = { model.reset() },
                title = if (release == null) {
                    L.str(context, "Update Check Failed")
                } else {
                    L.str(context, "Download Failed")
                },
                message = if (noAsset) {
                    L.str(context, "This release has no APK to download.")
                } else {
                    current.message
                },
                confirmAction = when {
                    // No APK asset: the release page is the only way forward.
                    noAsset && release != null -> CouiDialogAction(
                        text = L.str(context, "Release Page"),
                        onClick = {
                            model.reset()
                            App.openURL.open(
                                android.net.Uri.parse(release.pageUrl),
                                inApp = false,
                                prefs = App.prefs,
                            )
                        },
                        style = CouiDialogActionStyle.Primary,
                    )

                    release != null -> CouiDialogAction(
                        text = L.str(context, "Retry"),
                        onClick = { model.download(release) },
                        style = CouiDialogActionStyle.Primary,
                    )

                    else -> CouiDialogAction(
                        text = L.str(context, "Retry"),
                        onClick = { model.check() },
                        style = CouiDialogActionStyle.Primary,
                    )
                },
                dismissAction = CouiDialogAction(
                    text = L.str(context, "Close"),
                    onClick = { model.reset() },
                ),
            )
        }
    }
}
