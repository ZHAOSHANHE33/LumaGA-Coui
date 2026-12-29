package com.bugenzhao.mnga.ui.coui

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.textfield.TextField
import com.itos.coui.textfield.UnderlinedTextField

/**
 * 输入框统一入口（无边框输入行）。
 *
 * 转发到 COUI 的 [TextField]：它没有 M3 那种描边，取而代之的是原厂风格的
 * 顶部小标题 + 焦点下划线，行高与按压反馈也和 ColorOS 设置页一致。
 *
 * 与 Material 3 `OutlinedTextField` 的对应关系：
 * - `label` → `title`（COUI 用纯文本，不是 composable 插槽）
 * - `placeholder` → `placeholder`（同样是纯文本）
 * - `singleLine` → `minLines = 1, maxLines = 1`
 * - `leadingIcon` → `leading`，`trailingIcon` → `trailing`
 *
 * 文案请先经 `L.str()` 本地化再传进来：COUI 的标题与占位符是纯文本，不能在
 * 插槽里放 composable。
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = minLines,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    TextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        readOnly = readOnly,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        title = title,
        placeholder = placeholder,
        leading = leading,
        trailing = trailing,
    )
}

/**
 * 输入框统一入口（带下划线与清除键）。
 *
 * 相比 [AppTextField] 多两样原厂能力：
 * - `clearable`：非空时自带一个「×」清除按钮
 * - `counter`：右侧字数计数
 *
 * 适合放在弹窗里（内容短、需要一键清空）。
 */
@Composable
fun AppUnderlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    clearable: Boolean = true,
    counter: String? = null,
    minLines: Int = 1,
    maxLines: Int = minLines,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    UnderlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        readOnly = readOnly,
        clearable = clearable,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        title = title,
        placeholder = placeholder,
        counter = counter,
        leading = leading,
        trailing = trailing,
    )
}

/**
 * 输入框统一入口（由 [TextFieldState] 驱动）。
 *
 * 需要直接控制光标选区时用它：贴图与 BBCode 工具栏会程序化地改写正文，
 * 只有拿到状态本身才能把选区摆到想要的位置。
 */
@Composable
fun AppTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    title: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = minLines,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    TextField(
        modifier = modifier,
        state = state,
        enabled = enabled,
        readOnly = readOnly,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        title = title,
        placeholder = placeholder,
        leading = leading,
        trailing = trailing,
    )
}
