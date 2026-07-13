package com.company.tunnelinspection.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全局崩溃捕获：
 * - install() 在 Application.onCreate 调用，把未捕获异常堆栈 + 机型信息落盘到
 *   getExternalFilesDir(null)/crash.log（无需存储权限）。
 * - promptIfPresent() 在 Activity 启动早期调用，若检测到上次崩溃日志则弹窗，
 *   可一键复制完整日志发给开发者（修复后自动清除，避免每次启动都弹）。
 */
object CrashReporter {

    private const val CRASH_FILE = "crash.log"

    fun install(application: android.app.Application) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val dir = application.getExternalFilesDir(null)
                if (dir != null) {
                    val log = File(dir, CRASH_FILE)
                    FileWriter(log, true).use { fw ->
                        PrintWriter(fw).use { pw ->
                            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                            pw.println("==== Crash @ $ts ====")
                            pw.println("MODEL=${Build.MODEL}")
                            pw.println("BRAND=${Build.BRAND}")
                            pw.println("DEVICE=${Build.DEVICE}")
                            pw.println("SDK=${Build.VERSION.SDK_INT}")
                            pw.println("RELEASE=${Build.VERSION.RELEASE}")
                            throwable.printStackTrace(pw)
                            pw.println()
                        }
                    }
                }
            } catch (_: Throwable) {
                // 落盘失败不影响系统默认崩溃处理
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    fun hasCrashLog(context: Context): Boolean {
        val f = crashFile(context) ?: return false
        return f.exists() && f.length() > 0
    }

    fun readLog(context: Context): String {
        val f = crashFile(context) ?: return ""
        return runCatching { f.readText() }.getOrDefault("")
    }

    fun clear(context: Context) {
        crashFile(context)?.delete()
    }

    private fun crashFile(context: Context): File? {
        val dir = context.getExternalFilesDir(null) ?: return null
        return File(dir, CRASH_FILE)
    }

    /** 若上次存在崩溃日志，弹窗提示并可一键复制完整日志（确认后自动清除） */
    fun promptIfPresent(activity: AppCompatActivity) {
        if (!hasCrashLog(activity)) return
        val log = readLog(activity)

        val textView = TextView(activity).apply {
            text = log
            setPadding(40, 30, 40, 10)
            textSize = 11f
            typeface = Typeface.MONOSPACE
        }
        val scroll = ScrollView(activity).apply { addView(textView) }

        AlertDialog.Builder(activity)
            .setTitle("检测到上次崩溃日志")
            .setView(scroll)
            .setPositiveButton("复制完整日志") { _, _ ->
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("crash_log", log))
                Toast.makeText(activity, "已复制，可发给开发者", Toast.LENGTH_SHORT).show()
                clear(activity)
            }
            .setNegativeButton("稍后") { _, _ -> clear(activity) }
            .show()
    }
}
