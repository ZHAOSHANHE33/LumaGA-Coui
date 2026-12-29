package com.bugenzhao.mnga.ui.screens.prefs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.bugenzhao.mnga.ui.coui.AppTextField
import com.bugenzhao.mnga.ui.coui.AppScaffold
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.switch.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.bugenzhao.mnga.ui.coui.AppTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bugenzhao.mnga.App
import com.bugenzhao.mnga.BuildConfig
import com.bugenzhao.mnga.protos.datamodel.Device
import com.bugenzhao.mnga.storage.ColorSchemeMode
import com.bugenzhao.mnga.storage.DateTimeStrategy
import com.bugenzhao.mnga.storage.ThemeColor
import com.bugenzhao.mnga.storage.TopicListOrder
import com.bugenzhao.mnga.storage.TopicResumeFrom
import com.bugenzhao.mnga.storage.WebApiStrategy
import com.bugenzhao.mnga.ui.components.GroupedList
import com.bugenzhao.mnga.ui.components.GroupedRow
import com.bugenzhao.mnga.ui.components.RowChevron
import com.bugenzhao.mnga.ui.nav.Navigator
import com.bugenzhao.mnga.ui.nav.Route
import com.bugenzhao.mnga.ui.screens.misc.CheckForUpdatesRow
import com.bugenzhao.mnga.ui.theme.FontScale
import com.bugenzhao.mnga.util.DownloadDestination
import com.bugenzhao.mnga.util.L
import kotlinx.coroutines.launch
import com.bugenzhao.mnga.ui.coui.AppDialog
import com.itos.coui.dialog.CouiDialogAction

/**
 * 设置页搜索索引：每组可被关键词命中的文本（行标题 + 分组名，中英双语）。
 * 搜索时只显示关键词命中的分组，并强制展开；清空后恢复原来的折叠状态。
 */
private object SettingsSearchKeys {
    const val APPEARANCE = "外观 颜色方案 主题色 跟随壁纸取色 字号 锁定屏幕旋转 始终将图片分享为文件 下载位置 appearance color scheme theme color wallpaper font size lock rotation share image file download location"
    const val GENERAL = "通用 始终使用内置 WebView 屏蔽内容 同步收藏 使用 NGA 经典图标 general webview block contents sync favorites classic icon"
    const val TOPIC_LIST = "主题列表 默认排序 屏蔽主题样式 显示版块快捷方式 多彩主题 紧凑主题列表 刷新按钮 滑动收藏 topic list default order blocked topics style forum shortcuts multicolor compact refresh swipe favorite"
    const val TOPIC_DETAILS = "主题详情 Web API 续读进度 被封禁时自动用浏览器打开 快速跳页 topic details resume reading progress auto open in browser when banned quick page jump web api"
    const val POST_ROW = "帖子楼层 日期显示 显示签名 显示楼主标识 显示注册日期 深色模式压暗图片 post row date display show signature author indicator user register date dim images dark mode"
    const val LABORATORY = "实验室 保存崩溃日志 启用签到 启动自动签到 laboratory save crash log enable clock in auto clock in launch"
    const val BACKEND = "后端 后端地址 设备标识 自定义 User-Agent backend base url device identity custom user agent"
    const val ABOUT = "关于 检查更新 about check for updates"
    val ALL = listOf(APPEARANCE, GENERAL, TOPIC_LIST, TOPIC_DETAILS, POST_ROW, LABORATORY, BACKEND, ABOUT)
}

/** Which picker dialog is currently presented. */
private enum class PickerKind {
    COLOR_SCHEME,
    THEME_COLOR,
    ORDER,
    HIDE_BLOCKED,
    WEB_API,
    RESUME,
    DATE_TIME,
    DEVICE,
}

private data class PickerOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
    val dot: Color? = null,
)

/**
 * The full-screen settings page, ported from `Views/PreferencesView.swift`.
 * Every preference of `PreferencesStorage` is wired to its `Pref` here. It
 * lives on the navigation stack (see [Route.Settings]), so pushing a settings
 * screen (block words, cache, about) slides it in like any other page, and
 * popping returns here with the list state restored.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesSheet(onDismiss: () -> Unit, navigator: Navigator? = null) {
    val context = LocalContext.current
    val prefs = App.prefs
    val scope = rememberCoroutineScope()

    val useRemote by App.favoriteForums.useRemote.flow.collectAsState()

    val colorSchemeRaw by prefs.colorSchemeRaw.flow.collectAsState()
    val themeColorRaw by prefs.themeColorRaw.flow.collectAsState()
    val dynamicColor by prefs.dynamicColorEnabled.flow.collectAsState()
    val topicListFontScalePercent by prefs.topicListFontScalePercent.flow.collectAsState()
    val postContentFontScalePercent by prefs.postContentFontScalePercent.flow.collectAsState()
    val alwaysPortrait by prefs.alwaysPortraitOnPhone.flow.collectAsState()
    val useInAppSafari by prefs.useInAppSafari.flow.collectAsState()
    val alwaysShareImageAsFile by prefs.alwaysShareImageAsFile.flow.collectAsState()
    val useClassicIcon by prefs.useClassicIcon.flow.collectAsState()
    val downloadDirectoryUri by prefs.downloadDirectoryUri.flow.collectAsState()
    val compactTopicList by prefs.topicListRowStyle.flow.collectAsState()
    val clockInEnabled by prefs.clockInEnabled.flow.collectAsState()
    val autoClockInOnLaunch by prefs.autoClockInOnLaunch.flow.collectAsState()
    val crashLogEnabled by prefs.crashLogEnabled.flow.collectAsState()

    val defaultOrderRaw by prefs.defaultTopicListOrderRaw.flow.collectAsState()
    val hideBlocked by prefs.topicListHideBlocked.flow.collectAsState()
    val showForumShortcut by prefs.topicListShowForumShortcut.flow.collectAsState()
    val subjectMulticolor by prefs.topicListSubjectMulticolor.flow.collectAsState()
    val showRefreshButton by prefs.topicListShowRefreshButton.flow.collectAsState()
    val swipeToFavor by prefs.topicListSwipeToFavor.flow.collectAsState()

    val webApiStrategyRaw by prefs.topicDetailsWebApiStrategyRaw.flow.collectAsState()
    val resumeFromRaw by prefs.resumeTopicFromRaw.flow.collectAsState()
    val autoOpenInBrowserWhenBanned by prefs.autoOpenInBrowserWhenBanned.flow.collectAsState()
    val showQuickPageJump by prefs.topicDetailsShowQuickPageJump.flow.collectAsState()

    val dateTimeStrategyRaw by prefs.postRowDateTimeStrategyRaw.flow.collectAsState()
    val showSignature by prefs.showSignature.flow.collectAsState()
    val showAuthorIndicator by prefs.postRowShowAuthorIndicator.flow.collectAsState()
    val showUserRegDate by prefs.postRowShowUserRegDate.flow.collectAsState()
    val dimImages by prefs.postRowDimImagesInDarkMode.flow.collectAsState()

    val requestOption by prefs.requestOption.collectAsState()
    val device = requestOption.device

    fun releaseDownloadDirectoryPermission(uriString: String) {
        if (uriString.isBlank()) return
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    val downloadFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val permissionPersisted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }.isSuccess
            if (permissionPersisted) {
                if (downloadDirectoryUri != uri.toString()) {
                    releaseDownloadDirectoryPermission(downloadDirectoryUri)
                }
                prefs.downloadDirectoryUri.value = uri.toString()
            }
        }
    }


    var picker by remember { mutableStateOf<PickerKind?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var baseURLText by remember(requestOption.baseUrlV2) {
        mutableStateOf(requestOption.baseUrlV2)
    }
    var customUAText by remember(requestOption.customUa) {
        mutableStateOf(requestOption.customUa)
    }

    fun dismiss() {
        onDismiss()
    }

    val listState = rememberLazyListState()

    /** Open a settings screen; coming back is a plain pop. */
    fun pushScreen(route: Route) {
        navigator?.push(route)
    }

    val themeColor = ThemeColor.fromRaw(themeColorRaw)
    val colorScheme = ColorSchemeMode.fromRaw(colorSchemeRaw)
    val defaultOrder = TopicListOrder.fromRaw(defaultOrderRaw)
    val webApiStrategy = WebApiStrategy.fromRaw(webApiStrategyRaw)
    val resumeFrom = TopicResumeFrom.fromRaw(resumeFromRaw)
    val dateTimeStrategy = DateTimeStrategy.fromRaw(dateTimeStrategyRaw)

    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = {
                    Text(
                        L.str(context, "Settings"),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { dismiss() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = L.str(context, "Done"),
                        )
                    }
                },
            )
        },
    ) { padding ->
        val query = searchQuery.trim()
        val searching = query.isNotEmpty()
        val anyMatch = !searching || SettingsSearchKeys.ALL.any {
            it.contains(query, ignoreCase = true)
        }
        Column(Modifier.fillMaxSize().padding(padding)) {
            SettingsSearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            )
            LazyColumn(
                Modifier.fillMaxSize().weight(1f),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
            // region Appearance（默认展开）
            item(key = "appearance") {
                Section(
                    header = L.str(context, "Appearance"),
                    icon = Icons.Outlined.Palette,
                    keywords = SettingsSearchKeys.APPEARANCE,
                    searchQuery = query,
                    initiallyExpanded = true,
                ) {
                    PickerRow(
                        icon = Icons.Outlined.Palette,
                        title = L.str(context, "Color Scheme"),
                        valueLabel = colorSchemeLabel(context, colorScheme),
                        onClick = { picker = PickerKind.COLOR_SCHEME },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    PickerRow(
                        icon = Icons.Outlined.ColorLens,
                        title = L.str(context, "Theme Color"),
                        valueLabel = L.str(context, themeColor.label),
                        onClick = { picker = PickerKind.THEME_COLOR },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Wallpaper,
                        title = "跟随壁纸取色",
                        checked = dynamicColor,
                        onChange = { prefs.dynamicColorEnabled.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    PickerRow(
                        icon = Icons.Outlined.FormatSize,
                        title = L.str(context, "Font Size"),
                        valueLabel = fontSizeSummaryLabel(
                            context,
                            topicListPercent = FontScale.normalizePercent(topicListFontScalePercent),
                            postContentPercent = FontScale.normalizePercent(postContentFontScalePercent),
                        ),
                        onClick = { pushScreen(Route.FontSizeSettings) },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Lock,
                        title = L.str(context, "Lock Screen Rotation"),
                        checked = alwaysPortrait,
                        onChange = { prefs.alwaysPortraitOnPhone.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Image,
                        title = L.str(context, "Always Share Image as File"),
                        checked = alwaysShareImageAsFile,
                        onChange = { prefs.alwaysShareImageAsFile.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    DownloadLocationRow(
                        icon = Icons.Outlined.Folder,
                        title = L.str(context, "Download Location"),
                        valueLabel = DownloadDestination.label(downloadDirectoryUri),
                        isCustom = downloadDirectoryUri.isNotBlank(),
                        onChoose = {
                            downloadFolderPicker.launch(
                                downloadDirectoryUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
                            )
                        },
                        onUseDefault = {
                            releaseDownloadDirectoryPermission(downloadDirectoryUri)
                            prefs.downloadDirectoryUri.value = ""
                        },
                    )
                }
            }
            // endregion

            // region General（默认展开）
            item(key = "general") {
                Section(
                    header = L.str(context, "General"),
                    icon = Icons.Outlined.Tune,
                    keywords = SettingsSearchKeys.GENERAL,
                    searchQuery = query,
                    initiallyExpanded = true,
                ) {
                    SwitchRow(
                        icon = Icons.Outlined.Language,
                        title = L.str(context, "Always Use In-App WebView"),
                        checked = useInAppSafari,
                        onChange = { prefs.useInAppSafari.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    NavigationRow(
                        icon = Icons.Outlined.Block,
                        title = L.str(context, "Block Contents"),
                        onClick = { pushScreen(Route.BlockWords) },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Sync,
                        title = L.str(context, "Sync Favorites"),
                        checked = useRemote,
                        onChange = { next ->
                            App.favoriteForums.useRemote.value = next
                            scope.launch { App.favoriteForums.sync() }
                        },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Style,
                        title = L.str(context, "Use NGA Classic Icon"),
                        checked = useClassicIcon,
                        onChange = { next ->
                            prefs.useClassicIcon.value = next
                            applyLauncherIcon(context, next)
                        },
                    )
                }
            }
            // endregion

            // region Topic List（默认折叠，标题右侧显示当前排序）
            item(key = "topic-list") {
                Section(
                    header = L.str(context, "Topic List"),
                    icon = Icons.Outlined.FormatListBulleted,
                    keywords = SettingsSearchKeys.TOPIC_LIST,
                    searchQuery = query,
                    summary = orderLabel(context, defaultOrder),
                    initiallyExpanded = false,
                ) {
                    PickerRow(
                        icon = Icons.Outlined.Sort,
                        title = L.str(context, "Default Order"),
                        valueLabel = orderLabel(context, defaultOrder),
                        onClick = { picker = PickerKind.ORDER },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    PickerRow(
                        icon = Icons.Outlined.VisibilityOff,
                        title = L.str(context, "Blocked Topics Style"),
                        valueLabel = if (hideBlocked) {
                            L.str(context, "Hide Topic")
                        } else {
                            L.str(context, "Redact Subject")
                        },
                        onClick = { picker = PickerKind.HIDE_BLOCKED },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Apps,
                        title = L.str(context, "Show Forum Shortcuts"),
                        checked = showForumShortcut,
                        onChange = { prefs.topicListShowForumShortcut.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.ColorLens,
                        title = L.str(context, "Multicolor Subject"),
                        checked = subjectMulticolor,
                        onChange = { prefs.topicListSubjectMulticolor.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.ViewList,
                        title = L.str(context, "Compact Topic List"),
                        checked = compactTopicList,
                        onChange = { prefs.topicListRowStyle.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Filled.Refresh,
                        title = L.str(context, "Refresh Button"),
                        checked = showRefreshButton,
                        onChange = { prefs.topicListShowRefreshButton.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Swipe,
                        title = L.str(context, "Swipe to Favorite"),
                        checked = swipeToFavor,
                        onChange = { prefs.topicListSwipeToFavor.value = it },
                    )
                }
            }
            // endregion

            // region Topic Details（默认折叠）
            item(key = "topic-details") {
                Section(
                    header = L.str(context, "Topic Details"),
                    icon = Icons.Outlined.Description,
                    keywords = SettingsSearchKeys.TOPIC_DETAILS,
                    searchQuery = query,
                    summary = webApiStrategyLabel(context, webApiStrategy),
                    footer = L.str(context, "Web API Explained"),
                    initiallyExpanded = false,
                ) {
                    PickerRow(
                        icon = webApiStrategyIcon(webApiStrategy),
                        title = L.str(context, "Web API"),
                        valueLabel = webApiStrategyLabel(context, webApiStrategy),
                        onClick = { picker = PickerKind.WEB_API },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    PickerRow(
                        icon = Icons.Outlined.History,
                        title = L.str(context, "Resume Reading Progress"),
                        valueLabel = resumeFromLabel(context, resumeFrom),
                        onClick = { picker = PickerKind.RESUME },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.OpenInBrowser,
                        title = L.str(context, "Auto Open in Browser when Banned"),
                        checked = autoOpenInBrowserWhenBanned,
                        onChange = { prefs.autoOpenInBrowserWhenBanned.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Filled.SwapVert,
                        title = L.str(context, "Quick Page Jump"),
                        checked = showQuickPageJump,
                        onChange = { prefs.topicDetailsShowQuickPageJump.value = it },
                    )
                }
            }
            // endregion

            // region Post Row（默认折叠）
            item(key = "post-row") {
                Section(
                    header = L.str(context, "Post Row"),
                    icon = Icons.Outlined.ChatBubbleOutline,
                    keywords = SettingsSearchKeys.POST_ROW,
                    searchQuery = query,
                    summary = dateTimeStrategyLabel(context, dateTimeStrategy),
                    initiallyExpanded = false,
                ) {
                    PickerRow(
                        icon = Icons.Outlined.Schedule,
                        title = L.str(context, "Date Display"),
                        valueLabel = dateTimeStrategyLabel(context, dateTimeStrategy),
                        onClick = { picker = PickerKind.DATE_TIME },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Edit,
                        title = L.str(context, "Show Signature"),
                        checked = showSignature,
                        onChange = { prefs.showSignature.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Person,
                        title = L.str(context, "Show Author Indicator"),
                        checked = showAuthorIndicator,
                        onChange = { prefs.postRowShowAuthorIndicator.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.CalendarMonth,
                        title = L.str(context, "Show User Register Date"),
                        checked = showUserRegDate,
                        onChange = { prefs.postRowShowUserRegDate.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.DarkMode,
                        title = L.str(context, "Dim Images in Dark Mode"),
                        checked = dimImages,
                        onChange = { prefs.postRowDimImagesInDarkMode.value = it },
                    )
                }
            }
            // endregion

            // region Laboratory（默认折叠，含崩溃日志开关）
            item(key = "laboratory") {
                Section(
                    header = L.str(context, "Laboratory"),
                    icon = Icons.Filled.Science,
                    keywords = SettingsSearchKeys.LABORATORY,
                    searchQuery = query,
                    initiallyExpanded = false,
                ) {
                    SwitchRow(
                        icon = Icons.Outlined.BugReport,
                        title = L.str(context, "Save Crash Log"),
                        subtitle = L.str(
                            context,
                            "Save crash log to Download/LumaGA when the app crashes. Turn off to stop writing logs.",
                        ),
                        checked = crashLogEnabled,
                        onChange = { prefs.crashLogEnabled.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Filled.CheckCircle,
                        title = L.str(context, "Enable Clock In"),
                        checked = clockInEnabled,
                        onChange = { prefs.clockInEnabled.value = it },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    SwitchRow(
                        icon = Icons.Outlined.Event,
                        title = L.str(context, "Auto Clock In on Launch"),
                        checked = autoClockInOnLaunch,
                        onChange = { prefs.autoClockInOnLaunch.value = it },
                    )
                }
            }
            // endregion

            // region Backend（默认折叠）
            item(key = "backend") {
                Section(
                    header = L.str(context, "Backend"),
                    icon = Icons.Outlined.Dns,
                    keywords = SettingsSearchKeys.BACKEND,
                    searchQuery = query,
                    initiallyExpanded = false,
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        AppTextField(
                            value = baseURLText,
                            onValueChange = { baseURLText = it },
                            title = L.str(context, "LumaGA Backend"),
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(
                            onClick = { prefs.setBaseURL(baseURLText.trim()) },
                            enabled = baseURLText.trim() != requestOption.baseUrlV2,
                        ) { Text(L.str(context, "Apply")) }
                    }
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    PickerRow(
                        icon = Icons.Outlined.PhoneAndroid,
                        title = L.str(context, "Device Identity"),
                        valueLabel = deviceLabel(context, device),
                        onClick = { picker = PickerKind.DEVICE },
                    )
                    if (device == Device.CUSTOM) {
                        Divider(startIndent = 60.dp, endIndent = 16.dp)
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            AppTextField(
                                value = customUAText,
                                onValueChange = { customUAText = it },
                                title = L.str(context, "Custom User-Agent"),
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(
                                onClick = { prefs.setCustomUA(customUAText.trim()) },
                                enabled = customUAText.trim() != requestOption.customUa,
                            ) { Text(L.str(context, "Apply")) }
                        }
                    }
                }
            }
            // endregion

            // region About（默认展开）
            item(key = "about") {
                Section(
                    header = L.str(context, "About"),
                    icon = Icons.Outlined.Info,
                    keywords = SettingsSearchKeys.ABOUT,
                    searchQuery = query,
                    initiallyExpanded = true,
                ) {
                    NavigationRow(
                        icon = Icons.Outlined.Info,
                        title = L.str(context, "About"),
                        onClick = { pushScreen(Route.About) },
                    )
                    Divider(startIndent = 60.dp, endIndent = 16.dp)
                    CheckForUpdatesRow { navigator?.push(Route.Update) }
                }
            }
            // endregion

            if (searching && !anyMatch) {
                item(key = "search-empty") { SearchEmptyState() }
            }
            if (!searching) {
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
        }
    }
    // region picker dialogs
    val currentPicker = picker
    when (currentPicker) {
        PickerKind.COLOR_SCHEME ->
            PickerDialog(
                title = L.str(context, "Color Scheme"),
                options = ColorSchemeMode.entries.map {
                    PickerOption(it, colorSchemeLabel(context, it))
                },
                selected = colorScheme,
                onSelect = { prefs.colorSchemeRaw.value = it.raw },
                onDismiss = { picker = null },
            )
        PickerKind.THEME_COLOR ->
            PickerDialog(
                title = L.str(context, "Theme Color"),
                options = ThemeColor.entries.map {
                    PickerOption(it, L.str(context, it.label), dot = themeColorDot(it))
                },
                selected = themeColor,
                onSelect = { prefs.themeColorRaw.value = it.raw },
                onDismiss = { picker = null },
            )
        PickerKind.ORDER ->
            PickerDialog(
                title = L.str(context, "Default Order"),
                options = TopicListOrder.entries.map { PickerOption(it, orderLabel(context, it)) },
                selected = defaultOrder,
                onSelect = { prefs.defaultTopicListOrderRaw.value = it.raw },
                onDismiss = { picker = null },
            )
        PickerKind.HIDE_BLOCKED ->
            PickerDialog(
                title = L.str(context, "Blocked Topics Style"),
                options = listOf(
                    PickerOption(false, L.str(context, "Redact Subject")),
                    PickerOption(true, L.str(context, "Hide Topic")),
                ),
                selected = hideBlocked,
                onSelect = { prefs.topicListHideBlocked.value = it },
                onDismiss = { picker = null },
            )
        PickerKind.WEB_API ->
            PickerDialog(
                title = L.str(context, "Web API"),
                options = WebApiStrategy.entries.map {
                    PickerOption(
                        it,
                        webApiStrategyLabel(context, it),
                        icon = webApiStrategyIcon(it),
                        iconTint = if (it == WebApiStrategy.ONLY) {
                            MaterialTheme.colorScheme.error
                        } else {
                            null
                        },
                    )
                },
                selected = webApiStrategy,
                onSelect = { prefs.topicDetailsWebApiStrategyRaw.value = it.raw },
                onDismiss = { picker = null },
            )
        PickerKind.RESUME ->
            PickerDialog(
                title = L.str(context, "Resume Reading Progress"),
                options = TopicResumeFrom.entries.map { PickerOption(it, resumeFromLabel(context, it)) },
                selected = resumeFrom,
                onSelect = { prefs.resumeTopicFromRaw.value = it.raw },
                onDismiss = { picker = null },
            )
        PickerKind.DATE_TIME ->
            PickerDialog(
                title = L.str(context, "Date Display"),
                options = DateTimeStrategy.entries.map {
                    PickerOption(it, dateTimeStrategyLabel(context, it))
                },
                selected = dateTimeStrategy,
                onSelect = { prefs.postRowDateTimeStrategyRaw.value = it.raw },
                onDismiss = { picker = null },
            )
        PickerKind.DEVICE ->
            PickerDialog(
                title = L.str(context, "Device Identity"),
                options = Device.entries.map { PickerOption(it, deviceLabel(context, it)) },
                selected = device,
                onSelect = { prefs.setDevice(it) },
                onDismiss = { picker = null },
            )
        null -> {}
    }
    // endregion
}

// region row components

/**
 * 可折叠的设置分组：标题行右侧显示当前值摘要（如果给了）和旋转箭头，点击即可
 * 展开/收起。默认只展开高频分组，长尾项收起来，页面不至于一屏滚不完。
 * 折叠状态用 rememberSaveable 记住（LazyColumn 的 item 状态在滚出屏幕后会保留）。
 */
@Composable
private fun Section(
    header: String,
    icon: ImageVector? = null,
    summary: String? = null,
    footer: String? = null,
    initiallyExpanded: Boolean = true,
    keywords: String = "",
    searchQuery: String = "",
    content: @Composable () -> Unit,
) {
    val q = searchQuery.trim()
    val visible = q.isEmpty() ||
        keywords.contains(q, ignoreCase = true) ||
        header.contains(q, ignoreCase = true)
    if (visible) {
    val searching = q.isNotEmpty()
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val open = searching || expanded
    val colors = CouiPageDefaults.themeColors()
    val arrow by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "sectionArrow",
    )
    Column(Modifier.fillMaxWidth()) {
        GroupedList {
            Column {
                // 组头就是卡片第一行：52dp 高，整行可点，带图标、标题、摘要与旋转箭头。
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable(enabled = !searching) { expanded = !expanded }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        header,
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
                    visible = open,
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
        if (open && footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall,
                color = colors.summary,
                modifier = Modifier.padding(top = 6.dp, start = 16.dp, end = 16.dp),
            )
        }
    }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    GroupedRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        trailing = { Switch(checked = checked, onCheckedChange = onChange) },
    )
}

/** A row whose current value sits on the right, next to a chevron; tapping opens a picker. */
@Composable
private fun PickerRow(
    title: String,
    valueLabel: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    GroupedRow(
        onClick = onClick,
        title = title,
        icon = icon,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    valueLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = colors.summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                RowChevron()
            }
        },
    )
}

@Composable
private fun DownloadLocationRow(
    title: String,
    valueLabel: String,
    icon: ImageVector? = null,
    isCustom: Boolean,
    onChoose: () -> Unit,
    onUseDefault: () -> Unit,
) {
    val context = LocalContext.current
    val colors = CouiPageDefaults.themeColors()
    GroupedRow(
        onClick = onChoose,
        title = title,
        icon = icon,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    valueLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = colors.summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isCustom) {
                    TextButton(onClick = onUseDefault) {
                        Text(L.str(context, "Default"))
                    }
                }
                RowChevron()
            }
        },
    )
}

@Composable
private fun NavigationRow(
    title: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    GroupedRow(
        onClick = onClick,
        title = title,
        icon = icon,
        trailing = { RowChevron() },
    )
}

@Composable
private fun SettingsSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = CouiPageDefaults.themeColors()
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.summary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    L.str(context, "Search Settings"),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                    color = colors.summary,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    color = colors.title,
                ),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = L.str(context, "Clear"),
                    tint = colors.summary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchEmptyState() {
    val context = LocalContext.current
    val colors = CouiPageDefaults.themeColors()
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.summary,
            modifier = Modifier.size(32.dp),
        )
        Text(
            L.str(context, "No matching settings"),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = colors.title,
        )
        Text(
            L.str(context, "Try another keyword"),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = colors.summary,
        )
    }
}

@Composable
private fun <T> PickerDialog(
    title: String,
    options: List<PickerOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    AppDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirmAction = CouiDialogAction(
            text = L.str(context, "Cancel"),
            onClick = onDismiss,
        ),
    ) {
        // 不要在这里再套 verticalScroll：COUI 的 Dialog 内部已经会在内容
        // 超过可用高度时自动加滚动（Dialog.kt 里按 naturalHeight 判断）。
        // 嵌套可滚动组件会让内层拿到无限高度约束，直接抛
        // IllegalStateException —— 主题色有 13 个选项，最容易触发。
        Column {
            options.forEach { option ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onSelect(option.value)
                            onDismiss()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RadioButton(selected = option.value == selected)
                    if (option.dot != null) {
                        Box(Modifier.size(16.dp).background(option.dot, CircleShape))
                    }
                    option.icon?.let { icon ->
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = option.iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(option.label)
                }
            }
        }
    }
}

// endregion

// region label helpers

private fun colorSchemeLabel(context: android.content.Context, mode: ColorSchemeMode): String =
    when (mode) {
        ColorSchemeMode.AUTO -> L.str(context, "Auto")
        ColorSchemeMode.LIGHT -> L.str(context, "Light")
        ColorSchemeMode.DARK -> L.str(context, "Dark")
        ColorSchemeMode.CLASSIC -> "经典屎黄色"
    }

private fun fontSizeSummaryLabel(
    context: android.content.Context,
    topicListPercent: Int,
    postContentPercent: Int,
): String = when {
    topicListPercent == FontScale.DEFAULT_PERCENT &&
        postContentPercent == FontScale.DEFAULT_PERCENT ->
        L.str(context, "Standard")
    topicListPercent == postContentPercent ->
        "$topicListPercent%"
    else ->
        "${L.str(context, "Topic List Short")} $topicListPercent% · ${L.str(context, "Post Short")} $postContentPercent%"
}

private fun orderLabel(context: android.content.Context, order: TopicListOrder): String =
    when (order) {
        TopicListOrder.LAST_POST -> L.str(context, "Latest Replies")
        TopicListOrder.POST_DATE -> L.str(context, "Latest Topics")
    }

private fun resumeFromLabel(context: android.content.Context, from: TopicResumeFrom): String =
    when (from) {
        TopicResumeFrom.NONE -> L.str(context, "Disabled")
        TopicResumeFrom.LAST -> L.str(context, "Last Read Floor")
        TopicResumeFrom.HIGHEST -> L.str(context, "Highest Read Floor")
    }

private fun dateTimeStrategyLabel(
    context: android.content.Context,
    strategy: DateTimeStrategy,
): String =
    when (strategy) {
        DateTimeStrategy.AUTOMATIC -> L.str(context, "Auto")
        DateTimeStrategy.DETAILED -> L.str(context, "Detailed")
        DateTimeStrategy.TIME_AGO -> L.str(context, "Time Ago")
    }

private fun webApiStrategyLabel(context: android.content.Context, strategy: WebApiStrategy): String =
    when (strategy) {
        WebApiStrategy.DISABLED -> L.str(context, "Disabled")
        WebApiStrategy.SECONDARY -> L.str(context, "Secondary")
        WebApiStrategy.PRIMARY -> L.str(context, "Primary")
        WebApiStrategy.ONLY -> L.str(context, "Only Web API")
    }

private fun webApiStrategyIcon(strategy: WebApiStrategy): ImageVector = when (strategy) {
    WebApiStrategy.SECONDARY, WebApiStrategy.PRIMARY -> Icons.Filled.Science
    WebApiStrategy.ONLY -> Icons.Filled.Warning
    WebApiStrategy.DISABLED -> Icons.Filled.Lan
}

private fun deviceLabel(context: android.content.Context, device: Device): String =
    when (device) {
        Device.APPLE -> L.str(context, "iOS")
        Device.ANDROID -> L.str(context, "Android")
        Device.DESKTOP -> L.str(context, "Desktop")
        Device.WINDOWS_PHONE -> L.str(context, "Windows Phone")
        Device.CUSTOM -> L.str(context, "Custom")
        else -> L.str(context, "Unknown")
    }

@Composable
private fun themeColorDot(color: ThemeColor): Color {
    val dark = isSystemInDarkTheme()
    return Color(if (dark) color.darkColor else color.lightColor)
}

// endregion

/**
 * Switches the home-screen launcher icon by enabling one of the two
 * launcher activity aliases and disabling the other (Settings ->
 * Use NGA Classic Icon). Only one may be enabled at a time.
 */
private fun applyLauncherIcon(context: android.content.Context, useNGA: Boolean) {
    val pm = context.packageManager
    val pkg = context.packageName
    pm.setComponentEnabledSetting(
        android.content.ComponentName(pkg, "$pkg.Launcher"),
        if (useNGA) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        android.content.pm.PackageManager.DONT_KILL_APP,
    )
    pm.setComponentEnabledSetting(
        android.content.ComponentName(pkg, "$pkg.LauncherNGA"),
        if (useNGA) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        android.content.pm.PackageManager.DONT_KILL_APP,
    )
}
