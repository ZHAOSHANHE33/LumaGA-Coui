package com.bugenzhao.mnga.ui.coui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.theme.CouiTheme

/**
 * 弹窗统一入口。
 *
 * COUI 的 [Dialog] 用 `CouiDialogAction` 描述底部按钮、用纯文本描述标题与正文，
 * 和 Material 3 `AlertDialog` 的 composable 插槽不是一一对应，所以这里做一层收敛：
 * 业务侧只声明文案与回调，排版、圆角、按压反馈都交给 COUI。
 *
 * 两处必要的适配：
 *
 * 1. **Primary 样式必须带配色**。COUI 的 `CouiDialogAction` 构造函数里有
 *    `require(style != Primary || colors != null)`，缺 colors 会直接抛
 *    IllegalArgumentException。这里统一补，调用方只写 `style = Primary` 就行。
 * 2. **不启用玻璃材质**。COUI 要求窗口背景源「单节点专源，禁止跨窗复用」，
 *    而弹窗绘制在独立窗口里，把主窗口的源传进来会触发采样冲突。所以固定用
 *    纯色圆角卡片；想要材质，需要为弹窗单独建立一份不共享的源。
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
    val accent = CouiTheme.colorSchemeFor(dark).accent
    Dialog(
        onDismissRequest = onDismissRequest,
        confirmAction = confirmAction.withPrimaryColors(accent),
        title = title,
        message = message,
        dismissAction = dismissAction?.withPrimaryColors(accent),
        neutralAction = neutralAction?.withPrimaryColors(accent),
        dark = dark,
        material = null,
        backdrop = null,
        content = content,
    )
}

/** 给 Primary 样式补上宿主配色，其余样式原样返回。 */
private fun CouiDialogAction.withPrimaryColors(accent: Color): CouiDialogAction =
    if (style == CouiDialogActionStyle.Primary && colors == null) {
        copy(colors = CouiDialogDefaults.primaryActionColors(accent))
    } else {
        this
    }
