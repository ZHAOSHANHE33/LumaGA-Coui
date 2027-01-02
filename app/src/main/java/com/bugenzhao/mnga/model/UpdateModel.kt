package com.bugenzhao.mnga.model

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.bugenzhao.mnga.BuildConfig
import com.bugenzhao.mnga.util.AppUpdate
import com.bugenzhao.mnga.util.ReleaseInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Where the update flow currently stands. Only one flow runs at a time. */
sealed interface UpdateState {
    /** Nothing to show; the entry point is idle. */
    data object Idle : UpdateState

    data object Checking : UpdateState

    /** The running build is the latest release. */
    /** [release] 是本次查到的最新 Release（已是最新时用它展示版本日志）。 */
    data class UpToDate(val version: String, val release: ReleaseInfo? = null) : UpdateState

    data class Available(val release: ReleaseInfo) : UpdateState

    data class Downloading(
        val release: ReleaseInfo,
        val downloaded: Long,
        /** Content length, or `0` when the server sends none. */
        val total: Long,
        /** 当前下载源（镜像名或「GitHub 直连」），慢网时方便看清走的是哪条路。 */
        val source: String = "",
        /** 本次是否从上次中断的 `.part` 接着下。 */
        val resumed: Boolean = false,
        /** 最近一个统计窗口的下载速度（字节/秒），0 表示还没测出来。 */
        val speed: Long = 0L,
    ) : UpdateState {
        /** `0f..1f`, or `null` while the total is unknown. */
        val fraction: Float?
            get() = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else null
    }

    /** The APK is on disk, waiting for the user to launch the installer. */
    data class Downloaded(val release: ReleaseInfo, val file: File) : UpdateState

    /**
     * The installer needs "install unknown apps" for LumaGA; [file] is kept so
     * the install can be retried once the user comes back from Settings.
     */
    data class NeedsInstallPermission(val release: ReleaseInfo, val file: File) : UpdateState

    /** [release] is set when the failure is retryable by re-downloading. */
    data class Failed(val message: String, val release: ReleaseInfo? = null) : UpdateState
}

/**
 * Drives the "check for updates" flow against the latest GitHub release:
 * compare versions, download the APK asset with progress, then hand it to the
 * system package installer.
 *
 * App-scoped on purpose — a download keeps running while the settings sheet is
 * dismissed, and its progress is still there when the user comes back.
 */
class UpdateModel(
    private val scope: CoroutineScope,
    private val context: Context,
) {

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    private var job: Job? = null

    /** Cached APKs live here; only the release being installed is kept. */
    private val downloadDir: File get() = File(context.cacheDir, "updates")

    val isBusy: Boolean
        get() = _state.value is UpdateState.Checking || _state.value is UpdateState.Downloading

    /** Dismiss whatever the flow is showing. A running download is cancelled. */
    fun reset() {
        job?.cancel()
        job = null
        _state.value = UpdateState.Idle
    }

    /** 系统是否允许本应用发起安装（"安装未知应用"权限）。 */
    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /**
     * 用户从系统「安装未知应用」设置页授权返回后调用：只要待安装包还在、
     * 权限已经拿到，就自动拉起安装器，不必再手点一次「安装更新」。
     */
    fun resumeInstallIfNeeded() {
        val pending = _state.value as? UpdateState.NeedsInstallPermission ?: return
        if (context.packageManager.canRequestPackageInstalls()) {
            install(pending.release, pending.file)
        }
    }

    /** [force] 用于页面里的「重新检查」：即使上次结果还在也重新拉一次。 */
    fun check(force: Boolean = false) {
        if (isBusy) return
        _state.value = UpdateState.Checking
        job = scope.launch {
            AppUpdate.fetchLatestRelease()
                .onSuccess { release ->
                    _state.value =
                        if (AppUpdate.isNewer(release.version)) {
                            UpdateState.Available(release)
                        } else {
                            // Whatever sits in the cache is the running version
                            // by now, so it is only taking up space.
                            withContext(Dispatchers.IO) {
                                downloadDir.listFiles()?.forEach { it.delete() }
                            }
                            UpdateState.UpToDate(AppUpdate.currentVersion, release)
                        }
                }
                .onFailure { error ->
                    _state.value = UpdateState.Failed(error.readableMessage())
                }
        }
    }

    fun download(release: ReleaseInfo) {
        if (isBusy) return
        val url = release.apkUrl
        if (url == null) {
            // Nothing to install; send the user to the release page instead.
            _state.value = UpdateState.Failed(NO_ASSET, release)
            return
        }
        _state.value = UpdateState.Downloading(release, 0, release.apkSize)
        job = scope.launch {
            runCatching { downloadApk(url, release) }
                .onSuccess { file -> _state.value = UpdateState.Downloaded(release, file) }
                .onFailure { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    _state.value = UpdateState.Failed(error.readableMessage(), release)
                }
        }
    }

    /**
     * Launch the system installer for an already-downloaded APK. Moves to
     * [UpdateState.NeedsInstallPermission] when the app may not request
     * installs yet, so the caller can walk the user through Settings.
     */
    fun install(release: ReleaseInfo, file: File) {
        if (!file.exists()) {
            _state.value = UpdateState.Failed("安装包已不存在，请重新下载", release)
            return
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsInstallPermission(release, file)
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK
            )
        }
        runCatching { context.startActivity(intent) }
            .onSuccess {
                // 安装器已经拉起：回到「已下载，待安装」，权限提示随之消失。
                if (_state.value is UpdateState.NeedsInstallPermission) {
                    _state.value = UpdateState.Downloaded(release, file)
                }
            }
            .onFailure { _state.value = UpdateState.Failed(it.readableMessage(), release) }
    }

    /** Open the per-app "install unknown apps" toggle. */
    fun openInstallPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /**
     * 多源下载：先并发探测各加速镜像的实际吞吐并排序，从最快的开始；
     * 中途速度低于阈值就自动换下一个源，已下载字节保留在 `.part` 里续传。
     * 官方直连始终在最后兜底。参考 NetMusic 的 UpdateRepository 实现。
     */
    private suspend fun downloadApk(url: String, release: ReleaseInfo): File =
        withContext(Dispatchers.IO) {
            downloadDir.mkdirs()
            val target = File(downloadDir, "LumaGA-${release.version}.apk")
            val partial = File(target.path + ".part")

            // 已完整下载过：直接收尾，不再走网络。
            if (isComplete(partial, release.apkSize)) {
                if (target.exists()) target.delete()
                partial.renameTo(target)
                return@withContext target
            }

            val expected = release.apkSize
            // 上次下过一点但还没完成：检查大小是否仍合理，过大则从头再来。
            var existing = if (partial.exists()) partial.length() else 0L
            if (expected > 0 && existing > expected) {
                partial.delete()
                existing = 0L
            }

            val sources = rankSources(AppUpdate.downloadSources(url))
            var lastError = "没有可用的下载源"

            for ((index, source) in sources.withIndex()) {
                if (index > 0) {
                    // 换源后重新读取续传起点（上一个源可能又写进去一些）。
                    existing = if (partial.exists()) partial.length() else 0L
                    _state.value = UpdateState.Downloading(
                        release, existing, expected, source.label, existing > 0,
                    )
                }
                when (val result = trySource(source, partial, existing, expected, release)) {
                    is SourceResult.Done -> {
                        if (!isComplete(partial, expected)) {
                            lastError = "下载不完整（${partial.length()} / $expected 字节）"
                            continue
                        }
                        // 只保留当前版本的包，清掉历史残留。
                        downloadDir.listFiles()?.forEach { file ->
                            if (file != partial) runCatching { file.delete() }
                        }
                        if (target.exists()) target.delete()
                        if (!partial.renameTo(target)) {
                            partial.copyTo(target, overwrite = true)
                            partial.delete()
                        }
                        val invalid = verifyApk(target)
                        if (invalid != null) {
                            target.delete()
                            throw IOException(invalid)
                        }
                        return@withContext target
                    }

                    is SourceResult.Switch -> {
                        lastError = result.reason
                        // 还有别的源可试就继续；这是最后一个源则循环自然结束。
                    }
                }
            }
            throw IOException(lastError)
        }

    /** 并发探测每个源读取 [AppUpdate.PROBE_BYTES] 的实测速率（字节/秒），从快到慢排序。 */
    private suspend fun rankSources(sources: List<AppUpdate.DownloadSource>): List<AppUpdate.DownloadSource> =
        coroutineScope {
            val measured = sources.map { source ->
                async(Dispatchers.IO) { source to probeSpeed(source) }
            }.awaitAll()
            val alive = measured.filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
            val dead = measured.filter { it.second <= 0 }.map { it.first }
            alive + dead
        }

    /**
     * 探测单个源。按耗时折算 B/s——只数读到的字节数会让 15 KB/s 的慢源
     * 在 6 秒内也读满窗口，排序就失去区分度。读到的内容不足视为错误页。
     */
    private fun probeSpeed(source: AppUpdate.DownloadSource): Long {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(source.url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = PROBE_TIMEOUT_MS
                readTimeout = PROBE_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Range", "bytes=0-${AppUpdate.PROBE_BYTES - 1}")
            }
            if (connection.responseCode !in 200..299) return 0L
            val started = System.currentTimeMillis()
            var got = 0
            val buffer = ByteArray(8 * 1024)
            connection.inputStream.use { input ->
                while (got < AppUpdate.PROBE_BYTES) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    got += read
                }
            }
            val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1)
            if (got < MIN_PROBE_BYTES) 0L else got * 1000L / elapsed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            0L
        } finally {
            connection?.disconnect()
        }
    }

    private sealed interface SourceResult {
        data object Done : SourceResult
        data class Switch(val reason: String) : SourceResult
    }

    /** 用单个源写 `.part`，已有内容时带 Range 续传；速度过低就返回 Switch 换源。 */
    private suspend fun trySource(
        source: AppUpdate.DownloadSource,
        partial: File,
        startAt: Long,
        expected: Long,
        release: ReleaseInfo,
    ): SourceResult = withContext(Dispatchers.IO) {
        val connection: HttpURLConnection
        try {
            connection = (URL(source.url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                if (startAt > 0) setRequestProperty("Range", "bytes=$startAt-")
            }
        } catch (e: Exception) {
            return@withContext SourceResult.Switch("连接失败：${e.javaClass.simpleName}")
        }

        try {
            val code = connection.responseCode
            if (code !in 200..299) return@withContext SourceResult.Switch("HTTP $code")
            val append = code == 206 && startAt > 0
            val remaining = connection.contentLengthLong
            val total = when {
                expected > 0 -> expected
                append && remaining > 0 -> startAt + remaining
                else -> remaining
            }
            var written = if (append) startAt else 0L
            var lastReported = written
            var windowAt = System.currentTimeMillis()
            var windowBytes = 0L

            val raf = RandomAccessFile(partial, "rw")
            try {
                if (append) raf.seek(startAt) else raf.setLength(0L)
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        raf.write(buffer, 0, read)
                        written += read
                        windowBytes += read

                        // 每 512KB 或速度窗口到点时更新一次 UI，避免疯狂重组。
                        val now = System.currentTimeMillis()
                        if (written - lastReported >= PROGRESS_STEP_BYTES ||
                            now - windowAt >= SPEED_WINDOW_MS
                        ) {
                            val speed = windowBytes * 1000L / (now - windowAt).coerceAtLeast(1)
                            lastReported = written
                            windowAt = now
                            windowBytes = 0L
                            _state.value = UpdateState.Downloading(
                                release, written, total, source.label, append, speed,
                            )
                            // 还有别的源可试、没下完、且明显过慢 —— 换源，字节保留。
                            if (speed > 0L && speed < AppUpdate.MIN_SPEED_BPS) {
                                return@withContext SourceResult.Switch(
                                    "当前源过慢（${speed / 1024} KB/s）",
                                )
                            }
                        }
                    }
                }
            } finally {
                raf.close()
            }

            if (total > 0 && written < total) {
                return@withContext SourceResult.Switch("连接中断（$written / $total）")
            }
            SourceResult.Done
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: IOException) {
            SourceResult.Switch("网络中断：${e.message ?: "IO 异常"}")
        } finally {
            connection.disconnect()
        }
    }

    private fun isComplete(file: File, expected: Long): Boolean =
        file.exists() && file.length() > 0 && (expected <= 0 || file.length() == expected)

    /**
     * 下载完成后交给系统安装器之前先自检一遍：APK 必须能被 PackageManager 解析、
     * 且包名与本应用一致。镜像返回的截断页 / 错误页即使凑够字节数也过不了这一关。
     * 通过返回 null，否则返回给用户看的原因。
     */
    @Suppress("DEPRECATION")
    private fun verifyApk(file: File): String? {
        val info = runCatching {
            context.packageManager.getPackageArchiveInfo(file.path, 0)
        }.getOrNull() ?: return "安装包校验失败（无法解析，可能下载到了错误页面）"
        if (info.packageName != context.packageName) {
            return "安装包校验失败（包名不匹配：${info.packageName}）"
        }
        return null
    }

    private fun Throwable.readableMessage(): String =
        message?.takeIf { it.isNotBlank() } ?: this::class.java.simpleName

    companion object {
        /** Sentinel message for "the release has no APK asset". */
        const val NO_ASSET = "no-apk-asset"

        private val USER_AGENT: String = "LumaGA/" + BuildConfig.VERSION_NAME
        private const val PROBE_TIMEOUT_MS = 6_000
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val PROGRESS_STEP_BYTES = 512L * 1024
        /** 速度统计窗口，太短会被 TCP 慢启动干扰。 */
        private const val SPEED_WINDOW_MS = 8_000L
        private const val MIN_PROBE_BYTES = 4 * 1024
    }
}
