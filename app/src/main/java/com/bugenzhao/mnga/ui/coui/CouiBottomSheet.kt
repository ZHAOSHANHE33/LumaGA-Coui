package com.bugenzhao.mnga.ui.coui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.itos.coui.sheet.BottomSheet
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
 */
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visible = remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    BottomSheet(
        visible = visible,
        // 显式关掉玻璃材质：面板绘制在独立窗口里，而 COUI 要求窗口背景源
        // 「单节点专源、禁止跨窗复用」，复用主窗口的源会触发采样冲突。
        // 想要材质需要单独建一份源，不适合在通用适配层里统一做。
        material = null,
        onDismissRequest = {
            if (visible.value) {
                visible.value = false
                scope.launch {
                    delay(300)
                    onDismissRequest()
                }
            }
        },
    ) {
        content()
    }
}
