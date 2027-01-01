package com.thepoo7an.unimate.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.BuildConfig
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.update.ApkUpdateState
import com.thepoo7an.unimate.data.update.AppUpdatePrefs
import com.thepoo7an.unimate.data.update.AvailableUpdate
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits

@Composable
fun UpdatesSettingsCard(
    updateState: ApkUpdateState,
    updatePrefs: AppUpdatePrefs,
    installNoticeRes: Int?,
    language: AppLanguage,
    calendarType: CalendarType,
    onToggleOnlineUpdates: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onDownload: (AvailableUpdate) -> Unit,
    onInstall: (AvailableUpdate, java.io.File) -> Unit,
    onOpenReleasesPage: (String?) -> Unit,
    onDismissAnnouncement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAnnouncement = updatePrefs.remoteConfig?.let { cfg ->
        val text = if (language == AppLanguage.PERSIAN) {
            cfg.announcementFa.ifBlank { cfg.announcementEn }
        } else {
            cfg.announcementEn.ifBlank { cfg.announcementFa }
        }
        val id = cfg.announcementId.ifBlank { cfg.updatedAt }
        if (text.isNotBlank() && id != updatePrefs.dismissedAnnouncementId) {
            id to text
        } else {
            null
        }
    }

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .testTag("settings_updates_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TintedIconBadge(
                    icon = UniMateIcons.Outlined.Download,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_section_updates),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_updates_current_version,
                            PersianDigits.format(BuildConfig.VERSION_NAME, language)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_updates_auto_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_updates_auto_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = updatePrefs.onlineUpdatesEnabled,
                    onCheckedChange = onToggleOnlineUpdates,
                    modifier = Modifier.testTag("settings_updates_auto_switch")
                )
            }

            activeAnnouncement?.let { (id, message) ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        TextButton(
                            onClick = { onDismissAnnouncement(id) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }
            }

            when (updateState) {
                ApkUpdateState.Idle -> {
                    val lastChecked = updatePrefs.lastCheckedAt?.let {
                        JalaliDateFormatter.formatDate(it, language, calendarType)
                    }
                    if (lastChecked != null) {
                        Text(
                            text = stringResource(R.string.settings_updates_last_checked, lastChecked),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ApkUpdateState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_updates_checking),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is ApkUpdateState.UpToDate -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                if (updateState.catalogUpdated) {
                                    R.string.settings_updates_up_to_date_catalog
                                } else {
                                    R.string.settings_updates_up_to_date
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is ApkUpdateState.UpdateAvailable -> {
                    val update = updateState.update
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.settings_updates_available_title,
                                    PersianDigits.format(update.versionName, language)
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val sizeLabel = if (update.apkSizeBytes > 0L) {
                                val mb = update.apkSizeBytes.toDouble() / (1024.0 * 1024.0)
                                " • " + PersianDigits.format(String.format(java.util.Locale.US, "%.1f", mb), language) + " MB"
                            } else ""
                            Text(
                                text = stringResource(R.string.settings_updates_selected_file, update.apkName + sizeLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (update.changelog.isNotBlank()) {
                                Text(
                                    text = update.changelog,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { onDownload(update) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_updates_download_button")
                                ) {
                                    Text(stringResource(R.string.settings_updates_download_install))
                                }
                                OutlinedButton(
                                    onClick = { onOpenReleasesPage(update.htmlUrl) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(stringResource(R.string.settings_updates_open_github))
                                }
                            }
                        }
                    }
                }
                is ApkUpdateState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(
                                R.string.settings_updates_downloading,
                                PersianDigits.formatNumber(updateState.progressPercent, language)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is ApkUpdateState.ReadyToInstall -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_updates_verified_ready,
                                    PersianDigits.format(updateState.update.versionName, language)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Button(
                            onClick = { onInstall(updateState.update, updateState.apkFile) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_updates_install_button")
                        ) {
                            Text(stringResource(R.string.settings_updates_install_now))
                        }
                    }
                }
                is ApkUpdateState.ChecksumMissing -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_updates_checksum_missing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(
                            onClick = { onOpenReleasesPage(updateState.update.htmlUrl) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(stringResource(R.string.settings_updates_open_github))
                        }
                    }
                }
                is ApkUpdateState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_updates_error, updateState.message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        updateState.fallbackUrl?.let { url ->
                            TextButton(onClick = { onOpenReleasesPage(url) }) {
                                Text(stringResource(R.string.settings_updates_open_github))
                            }
                        }
                    }
                }
            }

            if (installNoticeRes != null) {
                Text(
                    text = stringResource(installNoticeRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onCheckNow,
                    enabled = updateState !is ApkUpdateState.Checking && updateState !is ApkUpdateState.Downloading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_check_updates_button")
                ) {
                    Text(stringResource(R.string.settings_updates_check_button))
                }
                OutlinedButton(
                    onClick = { onOpenReleasesPage(null) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.settings_updates_open_github))
                }
            }
        }
    }
}
