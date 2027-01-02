package com.bugenzhao.mnga

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.theme.Coui
import com.tencent.bugly.crashreport.CrashReport
import com.bugenzhao.mnga.model.CurrentUserModel
import com.bugenzhao.mnga.model.NotificationModel
import com.bugenzhao.mnga.model.OpenURLModel
import com.bugenzhao.mnga.model.PlusModel
import com.bugenzhao.mnga.model.SchemesModel
import com.bugenzhao.mnga.model.ToastModel
import com.bugenzhao.mnga.model.UpdateModel
import com.bugenzhao.mnga.model.UsersModel
import com.bugenzhao.mnga.storage.AuthStorage
import com.bugenzhao.mnga.storage.BlockWordsStorage
import com.bugenzhao.mnga.storage.FavoriteForumsStorage
import com.bugenzhao.mnga.storage.PreferencesStorage
import com.bugenzhao.mnga.storage.SearchHistoryStorage
import com.bugenzhao.mnga.logicInitialConfigure
import com.bugenzhao.mnga.model.appScope
import com.bugenzhao.mnga.util.CrashLogger
import kotlinx.coroutines.launch

/** Application-scoped singletons, mirroring the SwiftUI environment objects. */
object App {
    var appContext: Context? = null
    /** App 是否至少有一个 Activity 处于前台（onStart..onStop）。后台时暂停通知轮询。 */
    @Volatile
    var isForeground: Boolean = false
    lateinit var prefs: PreferencesStorage
    lateinit var authStorage: AuthStorage
    lateinit var blockWords: BlockWordsStorage
    lateinit var favoriteForums: FavoriteForumsStorage
    lateinit var searchHistory: SearchHistoryStorage
    lateinit var users: UsersModel
    lateinit var currentUser: CurrentUserModel
    lateinit var notis: NotificationModel
    lateinit var schemes: SchemesModel
    lateinit var openURL: OpenURLModel
    lateinit var plus: PlusModel
    lateinit var update: UpdateModel
    lateinit var sharedPreferences: SharedPreferences

    val isInitialized: Boolean
        get() = ::prefs.isInitialized

    /** 通知模型就绪时立即刷新一次（`isInitialized` 只能在声明类内部访问）。 */
    fun refreshNotificationsIfReady() {
        if (::notis.isInitialized) notis.refreshNotis()
    }
}

class LumaGAApplication : Application() {

    override fun onCreate() {
        // 原版在这里设置 ComposeFoundationFlags.isPausableCompositionInPrefetchEnabled
        // = false 来绕开 Compose 1.11 的 PausableComposition 复用崩溃。本项目已经把
        // Compose 升到 1.12+（随 compileSdk 37 / AGP 9 一起），上游修复已包含在内，
        // 该 flag 也已被移除，因此不再需要这段兼容代码。
        super.onCreate()
        App.appContext = applicationContext

        // COUI 的默认样式必须在本进程创建任何 Compose UI 之前设置，且只能调用
        // 一次。CouiMaterial3Style 会在组件作用域内读取当前 MaterialTheme 反推
        // COUI 配色，所以主题色仍由 Theme.kt 单独控制。
        Coui.initialize(defaultStyle = CouiMaterial3Style())

        // 腾讯 Bugly 崩溃监控（AppID 配置在 gradle.properties 的 buglyAppId）。
        // 覆盖 Java/Kotlin 崩溃与 Rust liblogic.so 的 native 崩溃。
        if (BuildConfig.BUGLY_ENABLED) {
            CrashReport.initCrashReport(applicationContext, BuildConfig.BUGLY_APP_ID, BuildConfig.DEBUG)
        }

        // 本地崩溃日志：崩溃时把堆栈写到 Download/LumaGA/crash-*.txt。
        // 必须放在 Bugly 初始化之后——链到的上一个 handler 才是 Bugly 的，
        // 写盘完成后原样转交，上报照常。是否写盘由设置里的「保存崩溃日志」开关决定。
        CrashLogger.install(this)

        // Global Coil image loader with GIF support (coil-gif). Without the
        // decoder, animated GIFs fail to render in posts and the viewer.
        //
        // 统一补 Referer：NGA 的图床（img.nga.178.com 等）有防盗链，请求头里
        // 没有站内来源会直接 403。这里给 Coil 的 OkHttp 客户端加一次拦截器，
        // 列表首图和正文配图都会带上，不影响其他网络请求。
        val imageClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Referer", "https://bbs.nga.cn")
                        .build()
                )
            }
            .build()
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .components { add(GifDecoder.Factory()) }
                .okHttpClient(imageClient)
                .build()
        )

        val prefs = getSharedPreferences("mnga", Context.MODE_PRIVATE)
        App.sharedPreferences = prefs
        App.prefs = PreferencesStorage(prefs).also { PreferencesStorage.shared = it }
        App.authStorage = AuthStorage(prefs).also { AuthStorage.shared = it }
        App.plus = PlusModel(prefs).also { PlusModel.shared = it }
        App.blockWords = BlockWordsStorage(prefs).also { BlockWordsStorage.shared = it }
        App.favoriteForums =
            FavoriteForumsStorage(this, prefs).also { FavoriteForumsStorage.shared = it }
        App.searchHistory =
            SearchHistoryStorage(prefs).also { SearchHistoryStorage.shared = it }
        App.users = UsersModel().also { UsersModel.shared = it }
        App.currentUser = CurrentUserModel(appScope, App.authStorage)
        App.notis = NotificationModel(appScope).also { NotificationModel.shared = it }
        App.schemes =
            SchemesModel(
                appScope,
                getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager,
            )
        App.openURL = OpenURLModel(this)
        App.update = UpdateModel(appScope, this)

        // Configure the Rust logic layer with an app-local writable directory.
        logicInitialConfigure(filesDir.path, isEmulator = isEmulator())

        // Sync favorites & watch auth changes.
        appScope.launch {
            App.favoriteForums.initialSync()
        }
        appScope.launch {
            App.authStorage.authChanged.collect {
                if (autoClockInOn()) {
                    App.currentUser.scheduleClockIn()
                }
                App.favoriteForums.initialSync()
            }
        }

        // 实验室功能「启动自动签到」：应用回到前台（启动/从后台切回）时补一次
        // 签到检查。Rust 缓存判定当天已签则零网络开销；跨天由每次回前台兜底。
        // 单 Activity 架构下 onActivityResumed 只发生在启动/回前台，频率极低。
        registerActivityLifecycleCallbacks(
            object : android.app.Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: android.app.Activity) {
                    if (autoClockInOn()) {
                        App.currentUser.scheduleClockIn()
                    }
                }

                override fun onActivityStarted(activity: android.app.Activity) {
                    App.isForeground = true
                    // 回到前台立即补一次通知检查，不用等下一个 60s 周期。
                    App.refreshNotificationsIfReady()
                }
                override fun onActivityDestroyed(activity: android.app.Activity) {}
                override fun onActivityPaused(activity: android.app.Activity) {}
                override fun onActivityStopped(activity: android.app.Activity) {
                    // 单 Activity 架构：onStop 即 App 离屏；配置变更（如字体缩放重建）不算。
                    if (!activity.isChangingConfigurations) App.isForeground = false
                }
                override fun onActivityCreated(
                    activity: android.app.Activity,
                    savedInstanceState: android.os.Bundle?,
                ) {
                }

                override fun onActivitySaveInstanceState(
                    activity: android.app.Activity,
                    outState: android.os.Bundle,
                ) {
                }
            }
        )

        // Route toast haptics.
        listOf(ToastModel.hud, ToastModel.banner, ToastModel.editorAlert)
            .forEach { model ->
                model.haptic = { type -> com.bugenzhao.mnga.util.Haptics.vibrate(this, type) }
            }
    }

    private fun autoClockInOn(): Boolean =
        App.prefs.clockInEnabled.value && App.prefs.autoClockInOnLaunch.value

    private fun isEmulator(): Boolean =
        (android.os.Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            android.os.Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
            android.os.Build.MODEL.contains("Emulator", ignoreCase = true) ||
            android.os.Build.MODEL.contains("Android SDK built for x86", ignoreCase = true) ||
            android.os.Build.MANUFACTURER.contains("Genymotion", ignoreCase = true) ||
            android.os.Build.PRODUCT.contains("sdk", ignoreCase = true))
}
