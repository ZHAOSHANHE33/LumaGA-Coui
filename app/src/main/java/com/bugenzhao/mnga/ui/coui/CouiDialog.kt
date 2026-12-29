package com.bugenzhao.mnga.ui.coui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme

/**
 * 弹窗统一入口。
 *
 * COUI 的 [Dialog] 用 `CouiDialogAction` 描述底部按钮、用纯文本描述标题与正文，
 * 和 Material 3 `AlertDialog` 的 composable 插槽不是一一对应，所以这里做一层收敛：
 * 业务侧只声明文案与回调，排版、圆角、按压反馈都交给 COUI。
 *
 * 主操作配色：COUI 17.0 起 `CouiDialogAction` 省略 `colors` 时会自动跟随主题
 * 填色，不再像早期 alpha 版那样强制要求调用方传色，所以这里不需要再补配色。
 *
 * 玻璃材质：弹窗绘制在独立窗口里，材质依赖宿主窗口的采样源。源由根部的
 * `ProvideCouiMenuBackdrop` 提供，这里通过 `rememberCouiWindowBackdrop()` 取用；
 * 取不到源（没有挂背景源或系统版本不够）时自动退回纯色卡片，不会崩。
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    confirmAction: CouiDialogAction,
    title: String? = null,
    message: String? = null,
    dismissAction: CouiDialogAction? = null,
    neutralAction: CouiDialogAction? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val dark = CouiTheme.isDark
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (windowBackdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(dark)
    } else {
        null
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        confirmAction = confirmAction,
        title = title,
        message = message,
        dismissAction = dismissAction,
        neutralAction = neutralAction,
        dark = dark,
        material = material,
        backdrop = windowBackdrop,
        content = content,
    )
}
