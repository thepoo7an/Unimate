package com.thepoo7an.unimate.data.crash

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.thepoo7an.unimate.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger

data class CrashDeviceMetadata(
    val versionName: String,
    val versionCode: Long,
    val sdkInt: Int,
    val deviceModel: String
)

/**
 * Writes uncaught exception details strictly to local app storage under filesDir/crash_logs
 * and always delegates back to the previous UncaughtExceptionHandler.
 */
object LocalCrashLogger {

    const val CRASH_LOGS_DIR = "crash_logs"
    const val MAX_CRASH_LOG_FILES = 5
    private const val TRUNCATION_NOTICE = "\n...[truncated]"

    private val sequenceCounter = AtomicInteger(0)

    fun install(context: Context) {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is LocalUncaughtExceptionHandler) return

        val appContext = context.applicationContext ?: context
        val logsDir = File(appContext.filesDir, CRASH_LOGS_DIR)
        val handler = createHandler(
            crashLogsDir = logsDir,
            metadataProvider = { collectDeviceMetadata(appContext) },
            previousHandler = current
        )
        Thread.setDefaultUncaughtExceptionHandler(handler)
    }

    fun createHandler(
        crashLogsDir: File,
        metadataProvider: () -> CrashDeviceMetadata,
        previousHandler: Thread.UncaughtExceptionHandler?,
        nowProvider: () -> Long = { System.currentTimeMillis() }
    ): Thread.UncaughtExceptionHandler {
        return LocalUncaughtExceptionHandler(
            crashLogsDir = crashLogsDir,
            metadataProvider = metadataProvider,
            previousHandler = previousHandler,
            nowProvider = nowProvider
        )
    }

    fun writeCrashReport(
        crashLogsDir: File,
        thread: Thread,
        throwable: Throwable,
        metadata: CrashDeviceMetadata,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!crashLogsDir.exists() && !crashLogsDir.mkdirs()) {
            return
        }
        val seq = sequenceCounter.incrementAndGet().toString().padStart(6, '0')
        val paddedTime = nowMillis.coerceAtLeast(0L).toString().padStart(16, '0')
        val logFile = File(crashLogsDir, "crash_${paddedTime}_${seq}.txt")
        val content = formatCrashReport(
            threadName = thread.name,
            throwable = throwable,
            metadata = metadata,
            nowMillis = nowMillis
        )
        logFile.writeText(content, Charsets.UTF_8)
        pruneOldLogs(crashLogsDir, MAX_CRASH_LOG_FILES)
    }

    fun listCrashLogs(crashLogsDir: File): List<File> {
        if (!crashLogsDir.exists() || !crashLogsDir.isDirectory) return emptyList()
        return crashLogsDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            ?: emptyList()
    }

    fun hasCrashLogs(crashLogsDir: File): Boolean = listCrashLogs(crashLogsDir).isNotEmpty()

    fun readLatestCrashLog(
        crashLogsDir: File,
        maxBytes: Int = 50 * 1024
    ): String? {
        val latest = listCrashLogs(crashLogsDir).firstOrNull() ?: return null
        val text = runCatching { latest.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        return truncateUtf8(text, maxBytes)
    }

    fun clearCrashLogs(crashLogsDir: File) {
        if (!crashLogsDir.exists() || !crashLogsDir.isDirectory) return
        crashLogsDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                runCatching { file.delete() }
            }
        }
    }

    internal fun formatCrashReport(
        threadName: String,
        throwable: Throwable,
        metadata: CrashDeviceMetadata,
        nowMillis: Long
    ): String {
        val timestampIso = DateTimeFormatter.ISO_INSTANT.format(
            Instant.ofEpochMilli(nowMillis).atOffset(ZoneOffset.UTC)
        )
        val stackWriter = StringWriter()
        PrintWriter(stackWriter).use { pw ->
            throwable.printStackTrace(pw)
        }
        return buildString {
            appendLine("=== UniMate Crash Report ===")
            appendLine("Timestamp (UTC): $timestampIso ($nowMillis)")
            appendLine("App Version: ${metadata.versionName} (${metadata.versionCode})")
            appendLine("Android SDK: ${metadata.sdkInt}")
            appendLine("Device Model: ${metadata.deviceModel}")
            appendLine("Thread: $threadName")
            appendLine()
            append(stackWriter.toString())
        }
    }

    private fun pruneOldLogs(crashLogsDir: File, maxFiles: Int) {
        val files = listCrashLogs(crashLogsDir)
        if (files.size <= maxFiles) return
        files.drop(maxFiles).forEach { file ->
            runCatching { file.delete() }
        }
    }

    private fun truncateUtf8(text: String, maxBytes: Int): String {
        if (maxBytes <= 0) return ""
        val encoded = text.toByteArray(Charsets.UTF_8)
        if (encoded.size <= maxBytes) return text

        val noticeBytes = TRUNCATION_NOTICE.toByteArray(Charsets.UTF_8)
        val budget = (maxBytes - noticeBytes.size).coerceAtLeast(0)
        val result = StringBuilder()
        var usedBytes = 0
        var i = 0
        while (i < text.length) {
            val codePoint = text.codePointAt(i)
            val charCount = Character.charCount(codePoint)
            val slice = text.substring(i, i + charCount)
            val sliceBytes = slice.toByteArray(Charsets.UTF_8).size
            if (usedBytes + sliceBytes > budget) break
            result.append(slice)
            usedBytes += sliceBytes
            i += charCount
        }
        if (noticeBytes.size <= maxBytes) {
            result.append(TRUNCATION_NOTICE)
        }
        return result.toString()
    }

    private fun collectDeviceMetadata(context: Context): CrashDeviceMetadata {
        val pkgInfo = runCatching {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()

        val versionName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }

        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val deviceModel = when {
            manufacturer.isEmpty() && model.isEmpty() -> "Unknown"
            model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isEmpty() -> model
            else -> "$manufacturer $model"
        }

        return CrashDeviceMetadata(
            versionName = versionName,
            versionCode = versionCode,
            sdkInt = Build.VERSION.SDK_INT,
            deviceModel = deviceModel
        )
    }

    private class LocalUncaughtExceptionHandler(
        private val crashLogsDir: File,
        private val metadataProvider: () -> CrashDeviceMetadata,
        private val previousHandler: Thread.UncaughtExceptionHandler?,
        private val nowProvider: () -> Long
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            try {
                writeCrashReport(
                    crashLogsDir = crashLogsDir,
                    thread = thread,
                    throwable = throwable,
                    metadata = metadataProvider(),
                    nowMillis = nowProvider()
                )
            } catch (_: Throwable) {
                // Never throw from the crash logger itself so default crash handling always runs.
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
