package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.crash.CrashDeviceMetadata
import com.thepoo7an.unimate.data.crash.LocalCrashLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CrashReportHandlerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testMetadata = CrashDeviceMetadata(
        versionName = "1.0.0",
        versionCode = 1L,
        sdkInt = 36,
        deviceModel = "Google Pixel"
    )

    @Test
    fun `handler writes crash file with metadata and stack trace and delegates to previous handler`() {
        val logsDir = File(tempFolder.root, LocalCrashLogger.CRASH_LOGS_DIR)
        var delegatedThread: Thread? = null
        var delegatedThrowable: Throwable? = null
        val previous = Thread.UncaughtExceptionHandler { thread, throwable ->
            delegatedThread = thread
            delegatedThrowable = throwable
        }

        val handler = LocalCrashLogger.createHandler(
            crashLogsDir = logsDir,
            metadataProvider = { testMetadata },
            previousHandler = previous,
            nowProvider = { 1_760_000_000_000L }
        )

        val currentThread = Thread.currentThread()
        val exception = IllegalStateException("Boom crash trace")
        handler.uncaughtException(currentThread, exception)

        assertSame(currentThread, delegatedThread)
        assertSame(exception, delegatedThrowable)
        assertTrue(LocalCrashLogger.hasCrashLogs(logsDir))

        val files = LocalCrashLogger.listCrashLogs(logsDir)
        assertEquals(1, files.size)
        val content = files.first().readText(Charsets.UTF_8)
        assertTrue(content.contains("App Version: 1.0.0 (1)"))
        assertTrue(content.contains("Android SDK: 36"))
        assertTrue(content.contains("Device Model: Google Pixel"))
        assertTrue(content.contains("Timestamp (UTC):"))
        assertTrue(content.contains("IllegalStateException: Boom crash trace"))
    }

    @Test
    fun `handler keeps at most 5 newest crash files`() {
        val logsDir = File(tempFolder.root, LocalCrashLogger.CRASH_LOGS_DIR)
        var clock = 1_760_000_000_000L
        var delegatedCount = 0
        val previous = Thread.UncaughtExceptionHandler { _, _ -> delegatedCount++ }

        val handler = LocalCrashLogger.createHandler(
            crashLogsDir = logsDir,
            metadataProvider = { testMetadata },
            previousHandler = previous,
            nowProvider = { clock }
        )

        repeat(7) { index ->
            clock += 1_000L
            handler.uncaughtException(Thread.currentThread(), RuntimeException("Crash #$index"))
        }

        assertEquals(7, delegatedCount)
        val remaining = LocalCrashLogger.listCrashLogs(logsDir)
        assertEquals(5, remaining.size)

        val newestContent = remaining.first().readText(Charsets.UTF_8)
        assertTrue(newestContent.contains("Crash #6"))
        val combinedContent = remaining.joinToString("\n") { it.readText(Charsets.UTF_8) }
        assertFalse(combinedContent.contains("Crash #0"))
        assertFalse(combinedContent.contains("Crash #1"))
        assertTrue(combinedContent.contains("Crash #2"))
    }

    @Test
    fun `handler never throws even when crash directory cannot be created and still delegates`() {
        // Point crashLogsDir at a regular file so mkdirs / file creation fails inside handler
        val blockingFile = tempFolder.newFile("not_a_directory")
        var delegated = false
        val previous = Thread.UncaughtExceptionHandler { _, _ -> delegated = true }

        val handler = LocalCrashLogger.createHandler(
            crashLogsDir = blockingFile,
            metadataProvider = { testMetadata },
            previousHandler = previous
        )

        handler.uncaughtException(Thread.currentThread(), IllegalArgumentException("Unwritable dir"))
        assertTrue(delegated)
    }

    @Test
    fun `readLatestCrashLog caps output at 50KB and clearCrashLogs deletes all files`() {
        val logsDir = File(tempFolder.root, LocalCrashLogger.CRASH_LOGS_DIR)
        logsDir.mkdirs()
        val hugeFile = File(logsDir, "crash_0000000000000001_000001.txt")
        hugeFile.writeText("A".repeat(80 * 1024), Charsets.UTF_8)

        val capped = LocalCrashLogger.readLatestCrashLog(logsDir, maxBytes = 50 * 1024)
        assertNotNull(capped)
        assertTrue(capped!!.toByteArray(Charsets.UTF_8).size <= 50 * 1024)
        assertTrue(capped.endsWith("...[truncated]"))

        LocalCrashLogger.clearCrashLogs(logsDir)
        assertFalse(LocalCrashLogger.hasCrashLogs(logsDir))
        assertNull(LocalCrashLogger.readLatestCrashLog(logsDir))
    }
}
