package com.bugenzhao.mnga.ui.screens.user

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.outlined.Badge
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bugenzhao.mnga.App
import com.bugenzhao.mnga.model.PlusFeature
import com.bugenzhao.mnga.protos.datamodel.AuthInfo
import com.bugenzhao.mnga.protos.datamodel.User
import com.bugenzhao.mnga.storage.BlockWordsStorage
import com.bugenzhao.mnga.ui.components.GroupedList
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
 * 视觉上按 COUI 设置页规范重排：卡片用 [GroupedList]，每行用 COUI 原厂的
 * [Item]（图标槽 + 标题 + 副标题 + 尾部槽），行间用 COUI 的分隔线；重复入口
 * 合并（顶部的账户卡片本身就是「我的资料」入口），多个账号的切换列表折叠到
 * 「切换账号」行里，默认只看当前账号。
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
    var accountsExpanded by rememberSaveable { mutableStateOf(false) }

    if (clockInEnabled) {
        LaunchedEffect(Unit) {
            App.currentUser.refreshTodayClockIn()
            App.currentUser.queryClockInStats()
        }
    }

    LazyColumn(
        modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 当前用户卡片。登录后整张卡片就是「我的资料」入口（原来的同名菜单项已合并掉）。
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
                        trailing = {
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = CouiPageDefaults.themeColors().summary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    ) {
                        App.authStorage.setIsSigning(true)
                    }
                }
            }
        }

        if (signedIn) {
            item(key = "section-quick") {
                GroupedList {
                    Column {
                        CenterRow(
                            icon = Icons.Filled.Notifications,
                            title = L.str(context, "Notifications"),
                            trailing = if (unreadCount > 0) {
                                { CountBadge(unreadCount, accent = true) }
                            } else null,
                        ) {
                            navigator.push(Route.Notifications)
                        }
                        Divider()
                        CenterRow(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = L.str(context, "Short Messages"),
                        ) {
                            if (checkPlusFeature(PlusFeature.SHORT_MESSAGE)) {
                                navigator.push(Route.ShortMessages)
                            }
                        }
                        Divider()
                        CenterRow(
                            icon = Icons.Filled.Bookmark,
                            title = L.str(context, "Favorite Topics"),
                        ) {
                            navigator.push(Route.Favorites)
                        }
                        Divider()
                        CenterRow(
                            icon = Icons.Filled.HistoryEdu,
                            title = L.str(context, "History"),
                        ) {
                            if (checkPlusFeature(PlusFeature.TOPIC_HISTORY)) {
                                navigator.push(Route.History)
                            }
                        }
                        Divider()
                        CenterRow(
                            icon = Icons.Outlined.Shield,
                            title = L.str(context, "Block Management"),
                            trailing = if (blockedUserCount > 0) {
                                { CountBadge(blockedUserCount, accent = false) }
                            } else null,
                        ) {
                            navigator.push(Route.BlockedUsers)
                        }
                    }
                }
            }
        }

        // 账号分区：当前账号始终显示，其余账号折叠在「切换账号」里。
        item(key = "section-accounts") {
            Column(Modifier.fillMaxWidth()) {
                SectionLabel(L.str(context, "Accounts"))
                GroupedList {
                    Column {
                        val accounts = allAuthInfos.sortedBy { it.uid }
                        val current = accounts.firstOrNull { it.uid == authInfo.uid }
                        val others = accounts.filter { it.uid != authInfo.uid }
                        if (current != null) {
                            AccountRow(info = current, selected = true) {}
                            Divider()
                        }
                        if (others.isNotEmpty()) {
                            CenterRow(
                                icon = Icons.Filled.Group,
                                title = L.str(context, "Switch Account"),
                                subtitle = if (accountsExpanded) null else {
                                    others.joinToString("、") { accountName(context, it) }
                                },
                                trailing = {
                                    Icon(
                                        Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = CouiPageDefaults.themeColors().summary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(if (accountsExpanded) 180f else 0f),
                                    )
                                },
                            ) {
                                accountsExpanded = !accountsExpanded
                            }
                            if (accountsExpanded) {
                                others.forEach { info ->
                                    Divider()
                                    AccountRow(info = info, selected = false) {
                                        if (checkPlusFeature(PlusFeature.MULTI_ACCOUNT)) {
                                            App.authStorage.setCurrentAuth(info)
                                        }
                                    }
                                }
                            }
                            Divider()
                        }
                        if (clockInEnabled) {
                            CenterRow(
                                icon = Icons.Filled.CheckCircle,
                                title = L.str(context, "Clock In"),
                                trailing = if (clockedIn) {
                                    {
                                        Text(
                                            L.str(context, "Clocked In"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else null,
                            ) {
                                navigator.push(Route.ClockIn)
                            }
                            Divider()
                        }
                        CenterRow(
                            icon = Icons.Filled.PersonAddAlt1,
                            title = L.str(context, "Add Account"),
                        ) {
                            if (checkPlusFeature(PlusFeature.MULTI_ACCOUNT)) {
                                App.authStorage.setIsSigning(true)
                            }
                        }
                        if (signedIn) {
                            Divider()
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
            }
        }

        // App settings entry.
        item(key = "section-links") {
            GroupedList {
                CenterRow(
                    icon = Icons.Filled.Settings,
                    title = L.str(context, "Settings"),
                    trailing = {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = CouiPageDefaults.themeColors().summary,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                ) {
                    navigator.push(Route.Settings)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp),
    )
}

/**
 * 个人中心的一行：COUI 原厂 [Item]（图标槽 + 标题 + 可选副标题 + 尾部槽），
 * 自带跟手按压反馈和 48dp 最小行高。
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
    Item(
        onClick = onClick,
        icon = {
            Icon(
                icon,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(22.dp),
            )
        },
        title = {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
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
            Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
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
    Item(
        onClick = if (selected) null else onClick,
        icon = {
            Icon(
                if (selected) Icons.Filled.Person else Icons.Outlined.Badge,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.summary,
                modifier = Modifier.size(22.dp),
            )
        },
        title = {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailing = {
            if (selected) {
                Text(
                    L.str(context, "Current Version"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent,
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
            modifier = Modifier.size(20.dp),
        )
    }
}
