package com.deniscerri.ytdl.util

import android.content.Context
import android.os.Build
import android.os.Process
import com.deniscerri.ytdl.BuildConfig
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.models.Format
import com.deniscerri.ytdl.database.models.LogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.system.exitProcess

/**
 * Stores uncaught exceptions on-device only. Diagnostic text is sanitized before it is
 * persisted, and no network or automatic sharing path is used here.
 */
class CrashListener(context: Context) : Thread.UncaughtExceptionHandler {

    private val appContext = context.applicationContext
    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun registerExceptionHandler() {
        val currentHandler = Thread.getDefaultUncaughtExceptionHandler()
        if (currentHandler !== this) {
            previousHandler = currentHandler
            Thread.setDefaultUncaughtExceptionHandler(this)
        }
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        val timestamp = System.currentTimeMillis()
        val report = makeReport("APP CRASH", thread.name, throwable)
        val stored = runCatching {
            runBlocking(Dispatchers.IO) {
                persistLog("APP CRASH", report, timestamp)
            }
        }.isSuccess

        if (!stored) {
            writeFallbackFile("crash", timestamp, report)
        }

        // Preserve Android's normal crash logging/termination after making a bounded
        // best-effort local copy. Never swallow the original uncaught exception.
        previousHandler
            ?.takeIf { it !== this }
            ?.let { handler -> runCatching { handler.uncaughtException(thread, throwable) } }
        Process.killProcess(Process.myPid())
        exitProcess(10)
    }

    /** Records a handled app-level error locally without changing the caller's recovery path. */
    fun recordHandledError(title: String, throwable: Throwable) {
        val timestamp = System.currentTimeMillis()
        val report = makeReport(title, Thread.currentThread().name, throwable)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val stored = runCatching { persistLog(title, report, timestamp) }.isSuccess
            if (!stored) {
                writeFallbackFile("error", timestamp, report)
            }
        }
    }

    /** Imports local fallback files into the existing on-device Logs list when Room is available. */
    fun recoverFallbackLogs() {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val directory = fallbackDirectory()
            val files = directory.listFiles()
                ?.filter { it.isFile && (it.name.startsWith("crash-") || it.name.startsWith("error-")) }
                ?.sortedBy { it.lastModified() }
                .orEmpty()

            for (file in files) {
                val content = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: continue
                val title = if (file.name.startsWith("crash-")) "APP CRASH" else "APP STARTUP ERROR"
                val timestamp = file.name.substringAfter('-').substringBefore('.').toLongOrNull()
                    ?: file.lastModified()
                val imported = runCatching { persistLog(title, content, timestamp) }.isSuccess
                if (imported) file.delete()
            }
        }
    }

    private suspend fun persistLog(title: String, content: String, timestamp: Long) {
        withTimeout(LOG_WRITE_TIMEOUT_MS) {
            val dao = DBManager.getInstance(appContext).logDao
            dao.insert(
                LogItem(
                    id = 0L,
                    title = title,
                    content = content,
                    format = Format("", "", "", "", "", 0, "", "", "", "", "", ""),
                    downloadType = DownloadType.command,
                    downloadTime = timestamp
                )
            )

            if (title == "APP CRASH" || title == "APP STARTUP ERROR") {
                val olderReports = dao.getAllLogs()
                    .filter { it.title == "APP CRASH" || it.title == "APP STARTUP ERROR" }
                    .drop(MAX_DATABASE_REPORTS)
                olderReports.forEach { dao.delete(it.id) }
            }
        }
    }

    private fun makeReport(title: String, threadName: String, throwable: Throwable): String {
        val raw = buildString {
            appendLine(title)
            appendLine("App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Thread: $threadName")
            appendLine()
            append(throwable.stackTraceToString())
        }
        val redacted = redact(raw)
        return if (redacted.length > MAX_REPORT_CHARS) {
            redacted.take(MAX_REPORT_CHARS) + "\n[report truncated]"
        } else {
            redacted
        }
    }

    private fun redact(input: String): String {
        return URL_PATTERN.replace(input, "[URL redacted]")
            .let { text -> BEARER_PATTERN.replace(text) { "${it.groupValues[1]} [redacted]" } }
            .let { text -> SENSITIVE_VALUE_PATTERN.replace(text) { "${it.groupValues[1]}${it.groupValues[2]}[redacted]" } }
    }

    private fun writeFallbackFile(kind: String, timestamp: Long, report: String) {
        runCatching {
            val directory = fallbackDirectory()
            if (!directory.exists() && !directory.mkdirs()) return@runCatching
            File(directory, "$kind-$timestamp.txt").writeText(report, Charsets.UTF_8)
            directory.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(MAX_FALLBACK_FILES)
                ?.forEach { it.delete() }
        }
    }

    private fun fallbackDirectory(): File = File(appContext.filesDir, FALLBACK_DIRECTORY)

    private companion object {
        const val LOG_WRITE_TIMEOUT_MS = 4_000L
        const val MAX_REPORT_CHARS = 40_000
        const val MAX_DATABASE_REPORTS = 30
        const val MAX_FALLBACK_FILES = 5
        const val FALLBACK_DIRECTORY = "crash_logs"

        val URL_PATTERN = Regex("(?i)\\b(?:https?|ftp)://[^\\s\"'<>]+")
        val BEARER_PATTERN = Regex("(?i)\\b(bearer|basic)\\s+[A-Za-z0-9._~+/=-]+")
        val SENSITIVE_VALUE_PATTERN = Regex(
            "(?i)\\b(api[_-]?key|access[_-]?token|refresh[_-]?token|token|password|secret|authorization|cookie)\\b(\\s*[:=]\\s*)[^\\s,;&]+"
        )
    }
}
