package com.bugenzhao.mnga.ui.coui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.itos.coui.layout.Scaffold
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar

/**
 * 页面容器的统一入口。
 *
 * 转发到 COUI 的 [Scaffold]：它会录制正文视口作为背景源，顶栏、底栏和 FAB 在采样
 * 层之外绘制，从而得到 ColorOS 17 的渐进模糊与轮廓光。直接用 Material 3 的
 * `Scaffold` 拿不到这套效果，因为 M3 的容器不会提供背景源。
 *
 * 与 M3 的差异只有两点，其余参数名保持一致以便逐页机械替换：
 * - 不支持 `snackbarHost`（本项目未使用）
 * - `floatingActionButton` 位于 [BoxScope] 内，和 M3 相同
 */
@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: (@Composable BoxScope.() -> Unit)? = null,
    containerColor: Color = CouiTheme.colorScheme.background,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        containerColor = containerColor,
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

/**
 * 顶栏统一入口。
 *
 * 必须放在 [AppScaffold] 的 `topBar` 槽位（或显式的 COUI backdrop 作用域）里：
 * COUI 顶栏要求能读到背景源，否则会在组帧时抛出异常。参数与 M3 的 `TopAppBar`
 * 同名，逐页替换只需改 import 和函数名。
 *
 * `dark` 交给 COUI 从 [CouiTheme.isDark] 推断，深浅色已由主题层的
 * `LocalCouiDarkTheme` 提供，不需要逐页传。
 */
@Composable
fun AppTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = title,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

/**
 * 页面底色：需要和 [AppScaffold] 的 `containerColor` 保持一致，否则在栏位之外
 * 会露出一条不同色的边。集中在这里方便以后统一调整。
 */
@Composable
fun appPageContainerColor(): Color = MaterialTheme.colorScheme.background
