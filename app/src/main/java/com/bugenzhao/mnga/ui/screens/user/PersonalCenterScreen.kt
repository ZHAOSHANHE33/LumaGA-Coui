package com.bugenzhao.mnga.ui.screens.user

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PersonRemoveAlt1
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bugenzhao.mnga.App
import com.bugenzhao.mnga.BuildConfig
import com.bugenzhao.mnga.model.PlusFeature
import com.bugenzhao.mnga.protos.datamodel.AuthInfo
import com.bugenzhao.mnga.protos.datamodel.User
import com.bugenzhao.mnga.storage.BlockWordsStorage
import com.bugenzhao.mnga.ui.components.GroupedList
import com.bugenzhao.mnga.ui.components.RowChevron
import com.bugenzhao.mnga.ui.coui.AppScaffold
import com.bugenzhao.mnga.ui.coui.AppTopAppBar
import com.bugenzhao.mnga.ui.nav.Navigator
import com.bugenzhao.mnga.ui.nav.Route
import com.bugenzhao.mnga.util.L
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item

/**
 * Personal center page: the former account bottom sheet (`UserMenuSheet`),
 * repackaged as a full page that slides in from the left.
 *
 * 视觉与设置页（`PreferencesSheet`）保持同一套语言：
 * - 每个分组是一张 24dp 圆角卡，组头是卡片第一行（52dp 高，可折叠）；
 * - 行高 56dp，图标统一放进 28dp 圆角底块（强调色 14% 底 + 16dp 线性图标）；
 * - 行间分隔线左缩进 60dp（16 边距 + 28 底块 + 16 图标间距），右 16dp；
 * - 页面底部一行 12sp 版本号，与设置页页脚一致。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalCenterScreen(navigator: Navigator) {
    val context = LocalContext.current
    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = {
                    Text(
                        L.str(context, "Personal Center"),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navigator.pop() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        PersonalCenterContent(
            navigator = navigator,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

@Composable
private fun PersonalCenterContent(
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val authInfo by App.authStorage.authInfo.collectAsState()
    val allAuthInfos by App.authStorage.allAuthInfos.collectAsState()
    val currentUser by App.currentUser.user.collectAsState()
    val unreadCount by App.notis.unreadCountAnimated.collectAsState()
    val blockWords by App.blockWords.words.collectAsState()
    val blockedUserCount = blockWords.count { it.word.startsWith(BlockWordsStorage.userPrefix) }
    val clockInEnabled by App.prefs.clockInEnabled.flow.collectAsState()
    val clockedIn by App.currentUser.todayClockedIn.collectAsState()

    val signedIn = authInfo.token.isNotEmpty()
    val currentAccountName = if (signedIn) accountName(context, authInfo) else null

    if (clockInEnabled) {
        LaunchedEffect(Unit) {
            App.currentUser.refreshTodayClockIn()
            App.currentUser.queryClockInStats()
        }
    }

    LazyColumn(
        modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 当前用户卡片。登录后整张卡片就是「我的资料」入口。
        item(key = "current-user") {
            GroupedList {
                if (signedIn) {
                    CurrentUserCard(user = currentUser) {
                        currentUser?.let { user ->
                            navigator.push(Route.UserProfile(user = user))
                        }
                    }
                } else {
                    CenterRow(
                        icon = Icons.Filled.Person,
                        title = L.str(context, "Sign in to NGA"),
                        subtitle = L.str(
                            context,
                            "Sign in to NGA and discover more features here.",
                        ),
                        trailing = { RowChevron() },
                    ) {
                        App.authStorage.setIsSigning(true)
                    }
                }
            }
        }

        if (signedIn) {
            item(key = "section-quick") {
                CenterSection(
                    icon = Icons.Outlined.Apps,
                    title = L.str(context, "Quick Access"),
                    initiallyExpanded = true,
                ) {
                    CenterRow(
                        icon = Icons.Filled.Notifications,
                        title = L.str(context, "Notifications"),
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (unreadCount > 0) CountBadge(unreadCount, accent = true)
                                RowChevron()
                            }
                        },
                    ) {
                        navigator.push(Route.Notifications)
                    }
                    RowDivider()
                    CenterRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = L.str(context, "Short Messages"),
                        trailing = { RowChevron() },
                    ) {
                        if (checkPlusFeature(PlusFeature.SHORT_MESSAGE)) {
                            navigator.push(Route.ShortMessages)
                        }
                    }
                    RowDivider()
                    CenterRow(
                        icon = Icons.Filled.Bookmark,
                        title = L.str(context, "Favorite Topics"),
                        trailing = { RowChevron() },
                    ) {
                        navigator.push(Route.Favorites)
                    }
                    RowDivider()
                    CenterRow(
                        icon = Icons.Filled.HistoryEdu,
                        title = L.str(context, "History"),
                        trailing = { RowChevron() },
                    ) {
                        if (checkPlusFeature(PlusFeature.TOPIC_HISTORY)) {
                            navigator.push(Route.History)
                        }
                    }
                    RowDivider()
                    CenterRow(
                        icon = Icons.Outlined.Shield,
                        title = L.str(context, "Block Management"),
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (blockedUserCount > 0) CountBadge(blockedUserCount, accent = false)
                                RowChevron()
                            }
                        },
                    ) {
                        navigator.push(Route.BlockedUsers)
                    }
                }
            }
        }

        // 账号分区：整组可折叠，组头摘要显示当前账号名。
        item(key = "section-accounts") {
            CenterSection(
                icon = Icons.Filled.Group,
                title = L.str(context, "Accounts"),
                summary = currentAccountName,
                initiallyExpanded = true,
            ) {
                val accounts = allAuthInfos.sortedBy { it.uid }
                accounts.forEachIndexed { index, info ->
                    if (index > 0) RowDivider()
                    AccountRow(
                        info = info,
                        selected = info.uid == authInfo.uid,
                    ) {
                        if (checkPlusFeature(PlusFeature.MULTI_ACCOUNT)) {
                            App.authStorage.setCurrentAuth(info)
                        }
                    }
                }
                if (clockInEnabled) {
                    if (accounts.isNotEmpty()) RowDivider()
                    CenterRow(
                        icon = Icons.Filled.CheckCircle,
                        title = L.str(context, "Clock In"),
                        trailing = if (clockedIn) {
                            {
                                Text(
                                    L.str(context, "Clocked In"),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = CouiPageDefaults.themeColors().summary,
                                )
                            }
                        } else null,
                    ) {
                        navigator.push(Route.ClockIn)
                    }
                }
                if (accounts.isNotEmpty() || clockInEnabled) RowDivider()
                CenterRow(
                    icon = Icons.Filled.PersonAddAlt1,
                    title = L.str(context, "Add Account"),
                ) {
                    if (checkPlusFeature(PlusFeature.MULTI_ACCOUNT)) {
                        App.authStorage.setIsSigning(true)
                    }
                }
                if (signedIn) {
                    RowDivider()
                    CenterRow(
                        icon = Icons.Filled.PersonRemoveAlt1,
                        title = L.str(context, "Sign Out"),
                        tint = MaterialTheme.colorScheme.error,
                        iconTint = MaterialTheme.colorScheme.error,
                    ) {
                        App.authStorage.clearCurrentAuth()
                    }
                }
            }
        }

        // App settings entry.
        item(key = "section-links") {
            GroupedList {
                CenterRow(
                    icon = Icons.Filled.Settings,
                    title = L.str(context, "Settings"),
                    trailing = { RowChevron() },
                ) {
                    navigator.push(Route.Settings)
                }
            }
        }

        item(key = "version-footer") {
            Text(
                "LumaGA ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = CouiPageDefaults.themeColors().summary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
            )
        }
    }
}

/** 与设置页一致的行分隔线：左缩进 60dp，右 16dp。 */
@Composable
private fun RowDivider() {
    Divider(startIndent = 60.dp, endIndent = 16.dp)
}

/**
 * 可折叠的分组卡片：与设置页 `Section` 同一套结构，组头就是卡片第一行（52dp）。
 */
@Composable
private fun CenterSection(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    initiallyExpanded: Boolean = true,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val colors = CouiPageDefaults.themeColors()
    val arrow by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "centerSectionArrow",
    )
    Column(Modifier.fillMaxWidth()) {
        GroupedList {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!summary.isNullOrEmpty()) {
                        Text(
                            summary,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                            color = colors.summary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Icon(
                        Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = colors.summary,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(16.dp)
                            .rotate(arrow),
                    )
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(animationSpec = tween(240)) +
                        fadeIn(animationSpec = tween(240)),
                    exit = shrinkVertically(animationSpec = tween(240)) +
                        fadeOut(animationSpec = tween(240)),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Divider(startIndent = 16.dp, endIndent = 16.dp)
                        content()
                    }
                }
            }
        }
    }
}

/**
 * 个人中心的一行：COUI 原厂 [Item]（图标底块 + 标题 + 可选副标题 + 尾部槽），
 * 与设置页 `GroupedRow` 同一规格：56dp 最小行高、16sp/500 标题。
 */
@Composable
private fun CenterRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color? = null,
    iconTint: Color = Color.Unspecified,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val sub = subtitle
    val resolvedIconTint = if (iconTint == Color.Unspecified) colors.accent else iconTint
    val chipBg = resolvedIconTint.copy(alpha = 0.14f)
    Item(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        onClick = onClick,
        iconSize = 28.dp,
        icon = {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(chipBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
        title = {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = tint ?: colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        summary = if (sub != null) {
            {
                Text(
                    sub,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = colors.summary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else null,
        trailing = { trailing?.invoke() },
    )
}

/** 尾部的小计数胶囊（未读数 / 屏蔽人数）。 */
@Composable
private fun CountBadge(count: Int, accent: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (accent) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            count.toString(),
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun accountName(context: android.content.Context, info: AuthInfo): String =
    info.cachedName.ifEmpty { info.uid.ifEmpty { L.str(context, "Unknown") } }

@Composable
private fun AccountRow(
    info: AuthInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val colors = CouiPageDefaults.themeColors()
    val name = accountName(context, info)
    val iconTint = if (selected) colors.accent else colors.summary
    Item(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        onClick = if (selected) null else onClick,
        iconSize = 28.dp,
        icon = {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (selected) Icons.Filled.Person else Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
        title = {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailing = {
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
    )
}

@Composable
private fun CurrentUserCard(
    user: User?,
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        UserView(
            user = user ?: User.getDefaultInstance(),
            style = UserViewStyle.NORMAL,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = L.str(LocalContext.current, "Accounts"),
            tint = colors.summary,
            modifier = Modifier.size(16.dp),
        )
    }
}
