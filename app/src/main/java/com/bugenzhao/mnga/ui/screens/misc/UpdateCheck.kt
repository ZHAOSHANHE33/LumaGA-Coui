package com.bugenzhao.mnga.ui.screens.misc

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.bugenzhao.mnga.BuildConfig
import com.bugenzhao.mnga.ui.components.GroupedRow
import com.bugenzhao.mnga.ui.components.RowChevron
import com.bugenzhao.mnga.util.L

/**
 * 「检查更新」入口行。设置页与关于页共用同一实现，点击后统一进入
 * [UpdateScreen]——检查、版本对比、更新内容、下载与安装都在那一个页面里完成。
 *
 * 早期版本在两个页面各挂了一份 `UpdateFlowDialogs()` 弹窗，共享 app 作用域的
 * 更新状态时会出现双弹窗同时弹出导致崩溃；页面化后不再有该问题。
 */
@Composable
fun CheckForUpdatesRow(onClick: () -> Unit) {
    val context = LocalContext.current
    GroupedRow(
        onClick = onClick,
        title = L.str(context, "Check for Updates"),
        subtitle = "v${BuildConfig.VERSION_NAME}",
        trailing = { RowChevron() },
    )
}
