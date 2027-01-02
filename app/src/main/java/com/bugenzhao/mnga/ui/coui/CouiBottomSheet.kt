package com.bugenzhao.mnga.ui.coui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.sheet.CouiSheetDefaults
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 底部面板统一入口。
 *
 * Material 3 的 `ModalBottomSheet` 是"调用即显示"，COUI 的 [BottomSheet] 则需要一个
 * `MutableState<Boolean>` 驱动可见性——这样它才能播放退场动画。两者的生命周期模型
 * 不同，所以这里做一层收口：
 *
 * 1. 首次组合时把 visible 置为 true，面板升起；
 * 2. 用户下滑 / 点外部 / 返回键触发关闭时，先置 false 让 COUI 播完退场动画，
 *    再延迟回调宿主的 `onDismissRequest`，避免组件被立刻移除导致动画被腰斩。
 *
 * 延迟值是保守估计（COUI 的退场动效经 Spring 收敛），宁可让宿主晚 300ms 卸载，
 * 也不要让面板"啪"地消失。
 *
 * 玻璃材质：面板绘制在独立窗口里，材质依赖宿主窗口的采样源。源由根部的
 * `ProvideCouiMenuBackdrop` 提供，这里通过 `rememberCouiWindowBackdrop()` 取用；
 * 取不到源（没有挂背景源或系统版本不够）时退回纯色面板，不会崩。
 *
 * @param scrollableContent 是否由面板自带一层竖直滚动来包裹内容（COUI 17 起默认
 *   `true`）。如果内容自己已经有 `Modifier.verticalScroll` / 列表，**必须传 `false`**：
 *   两层竖直滚动嵌套时，内层会被外层以无限高度测量并抛
 *   `IllegalStateException: Vertically scrollable component was measured with an
 *   infinity maximum height constraints`。
 */
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    scrollableContent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visible = remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val dark = CouiTheme.isDark
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (windowBackdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiSheetDefaults.material(dark)
    } else {
        null
    }

    BottomSheet(
        visible = visible,
        material = material,
        backdrop = windowBackdrop,
        scrollableContent = scrollableContent,
        onDismissRequest = {
            if (visible.value) {
                visible.value = false
                scope.launch {
                    // COUI BottomSheet 退场是弹簧动画（约 300ms 上下），留足 420ms 再卸载宿主。
                    delay(420)
                    onDismissRequest()
                }
            }
        },
    ) {
        content()
    }
}
