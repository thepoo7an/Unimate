package com.thepoo7an.unimate.data.repository

import android.content.Context
import com.thepoo7an.unimate.data.crash.LocalCrashLogger
import com.thepoo7an.unimate.domain.repository.CrashReportRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CrashReportRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CrashReportRepository {

    private val crashLogsDir: File
        get() = File(context.filesDir, LocalCrashLogger.CRASH_LOGS_DIR)

    override fun hasCrashReports(): Boolean =
        LocalCrashLogger.hasCrashLogs(crashLogsDir)

    override fun getLatestCrashReportText(maxBytes: Int): String? =
        LocalCrashLogger.readLatestCrashLog(crashLogsDir, maxBytes)

    override fun clearCrashReports() {
        LocalCrashLogger.clearCrashLogs(crashLogsDir)
    }
}
