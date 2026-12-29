package com.bugenzhao.mnga.ui.coui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu

/**
 * 项目侧菜单条目。
 *
 * COUI 的菜单是数据驱动的（`List<CouiMenuItem<T>>`），而业务侧习惯的是
 * 「每个条目自带回调」。这里做一层收敛：业务侧用 [CouiMenuEntry] 声明条目，
 * 适配层负责转成 COUI 的数据模型，并在点击后统一收起菜单。
 *
 * 与 Material 3 `DropdownMenuItem` 的对应关系：
 * - `text` → `text`
 * - `leadingIcon` → `icon`
 * - `trailingIcon`（对勾）→ `selected = true` + 菜单的 `showSelectionCheckmark`
 * - `enabled` → `enabled`
 *
 * `children` 非空表示这是二级菜单的父项：COUI 只负责展开它，不会提交业务值，
 * 因此父项的 `onClick` 不会触发。
 */
class CouiMenuEntry(
    val text: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    /** 当前选中项；配合菜单的 `showSelectionCheckmark` 在行尾显示对勾。 */
    val selected: Boolean = false,
    /** 独立开关的勾选状态；null 表示普通菜单项。与 [selected] 的样式相互独立。 */
    val checked: Boolean? = null,
    /** 在本项之前插入分隔线。 */
    val dividerBefore: Boolean = false,
    /** 图标自定义颜色；null 时沿用菜单项文字颜色。破坏性操作可传错误色。 */
    val iconTint: Color? = null,
    /** 二级菜单项；非空时本项只负责展开。 */
    val children: List<CouiMenuEntry> = emptyList(),
    /** 点击回调；为空表示该项不可提交（例如父项）。 */
    val onClick: (() -> Unit)? = null,
    /** 点击后是否收起菜单，默认收起。切换类操作可传 false 以便连续操作。 */
    val dismissOnClick: Boolean = true,
)

/**
 * 菜单统一入口。
 *
 * 转发到 COUI 的 [Menu]：它是 ColorOS 的原厂菜单形态——Fast Kawase 背景模糊
 * （API 33+）、原厂圆角与阴影、点击时的高亮遮罩、选中项的行尾对勾，还支持
 * 两级子菜单。Material 3 的 `DropdownMenu` 只有一块纯色矩形 + 阴影，观感差得多。
 *
 * 菜单绘制在独立 Popup 里，位置跟随调用处的布局锚点，因此调用方式与原来的
 * `DropdownMenu` 一致：外层用 `Box` 包住触发按钮和本组件。
 *
 * @param entries 菜单条目。
 * @param showSelectionCheckmark 是否在选中项行尾显示对勾。
 * @param headerText 顶部提示文本，不参与选择。
 * @param headerTextAlign 顶部提示文本的对齐方式。
 */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<CouiMenuEntry>,
    modifier: Modifier = Modifier,
    showSelectionCheckmark: Boolean = false,
    headerText: String? = null,
    headerTextAlign: TextAlign = TextAlign.Center,
) {
    Menu(
        modifier = modifier,
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        items = entries.map { it.toCouiItem() },
        onItemClick = { item ->
            item.value.onClick?.invoke()
            if (item.value.dismissOnClick) onDismissRequest()
        },
        showSelectionCheckmark = showSelectionCheckmark,
        headerText = headerText,
        headerTextAlign = headerTextAlign,
    )
}

/** 递归转成 COUI 的数据模型。 */
private fun CouiMenuEntry.toCouiItem(): CouiMenuItem<CouiMenuEntry> = CouiMenuItem(
    value = this,
    text = text,
    icon = icon,
    selected = selected,
    enabled = enabled,
    checked = checked,
    dividerBefore = dividerBefore,
    iconTint = iconTint,
    children = children.map { it.toCouiItem() },
)

/**
 * 实心方块图标。
 *
 * COUI 菜单的图标位只接受 [ImageVector]，而且渲染时一定会套一层着色
 * （`iconTint ?: 文字颜色`）。所以想显示颜色色块，就得配一个「纯色方块」图标，
 * 再用 [CouiMenuEntry.iconTint] 指定方块本身的颜色 —— SrcIn 着色会把方块填成该色。
 */
val ColorSwatchIcon: ImageVector = ImageVector.Builder(
    name = "couiColorSwatch",
    defaultWidth = 14.dp,
    defaultHeight = 14.dp,
    viewportWidth = 14f,
    viewportHeight = 14f,
    tintColor = Color.Unspecified,
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(0f, 0f)
        lineTo(14f, 0f)
        lineTo(14f, 14f)
        lineTo(0f, 14f)
        close()
    }
}.build()
