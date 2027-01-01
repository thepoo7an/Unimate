package com.thepoo7an.unimate.data.update

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** Clean abstraction over GitHub Releases updating and remote JSON sync for ViewModels & tests. */
interface AppUpdateGateway {
    val state: StateFlow<ApkUpdateState>
    val prefs: Flow<AppUpdatePrefs>
    suspend fun setOnlineUpdatesEnabled(enabled: Boolean)
    suspend fun dismissAnnouncement(id: String)
    suspend fun checkSilentlyIfDue()
    suspend fun checkForUpdatesAndSync(manual: Boolean = true)
    suspend fun downloadAndVerifyUpdate(update: AvailableUpdate)
    fun launchInstaller(apkFile: File): InstallLaunchResult
    fun openReleasesPage(url: String = RELEASES_PAGE_URL)
}
