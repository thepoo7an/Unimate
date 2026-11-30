package com.thepoo7an.unimate.domain.repository

interface CrashReportRepository {
    fun hasCrashReports(): Boolean
    fun getLatestCrashReportText(maxBytes: Int = DEFAULT_MAX_SHARE_BYTES): String?
    fun clearCrashReports()

    companion object {
        const val DEFAULT_MAX_SHARE_BYTES = 50 * 1024
    }
}
