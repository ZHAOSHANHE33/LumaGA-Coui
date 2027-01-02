package com.bugenzhao.mnga.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import com.bugenzhao.mnga.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * 崩溃日志落盘：未捕获异常发生时把完整堆栈写到
 * `Download/LumaGA/crash-<时间>.txt`，不用连电脑也能直接从文件管理器取出来。
 *
 * 开关存在 SharedPreferences 的 `crashLogEnabled`（默认开启）；关闭后 handler
 * 仍然安装，但**不会写任何文件**，直接交给原来的 handler。
 *
 * 实现要点：
 * - 必须在其他崩溃监控（如 Bugly）初始化**之后**调用 [install]，这样链到
 *   的「上一个 handler」才是它们，写完日志后原样转交，不影响上报。
 * - 崩溃线程里同步写文件，全部包在 runCatching 里，日志失败绝不能掩盖原异常。
 */
object CrashLogger {
    private const val PREFS_NAME = "mnga"
    private const val KEY_ENABLED = "crashLogEnabled"
    private const val FILE_PREFIX = "crash-"
    private const val SUBDIR = "LumaGA"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                if (isEnabled(appContext)) {
                    writeCrashLog(appContext, thread, throwable)
                }
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    /** handler 里不能用 App.prefs（崩溃可能发生在初始化完成之前），直接读盘。 */
    private fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    private fun writeCrashLog(context: Context, thread: Thread, throwable: Throwable) {
        val now = Date()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now)
        val fileName = "$FILE_PREFIX$stamp.txt"
        val body = buildReport(now, thread, throwable)
        // minSdk 36：公共下载目录统一走 MediaStore，无需任何存储权限。
        val saved = writeToDownloads(context, fileName, body)
        if (saved == null) {
            // 拿不到公共下载目录时退到应用专属目录，至少别把日志丢了。
            writeAppPrivate(context, fileName, body)
        }
    }

    private fun buildReport(now: Date, thread: Thread, throwable: Throwable): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(now)
        val stack = StringWriter().also { sw ->
            PrintWriter(sw).use { throwable.printStackTrace(it) }
        }.toString()
        return buildString {
            appendLine("==== LumaGA 崩溃日志 ====")
            appendLine("时间: $time")
            appendLine("版本: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("设备: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("系统: Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("线程: ${thread.name} (id=${thread.id})")
            appendLine()
            appendLine("==== 堆栈 ====")
            appendLine(stack)
        }
    }

    /** 写入 `Download/LumaGA/<fileName>`，成功返回展示路径，失败返回 null。 */
    private fun writeToDownloads(context: Context, fileName: String, body: String): String? {
        val resolver = context.contentResolver
        val relativePath = Environment.DIRECTORY_DOWNLOADS + "/" + SUBDIR
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = runCatching {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null
        return try {
            val out = resolver.openOutputStream(uri)
            if (out == null) {
                // 打不开输出流时清掉刚插入的 IS_PENDING 条目，避免相册/下载里留僵尸占位。
                runCatching { resolver.delete(uri, null, null) }
                return null
            }
            out.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "$relativePath/$fileName"
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    private fun writeAppPrivate(context: Context, fileName: String, body: String) {
        runCatching {
            val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "crash")
            dir.mkdirs()
            File(dir, fileName).writeText(body)
        }
    }
}
