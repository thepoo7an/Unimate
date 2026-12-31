package com.thepoo7an.unimate.presentation.permissions

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thepoo7an.unimate.R

/**
 * Shown on first run and after each app update. It explains every permission the app declares,
 * asks for the runtime ones through the Android permission dialog, and lets the user continue
 * without granting anything. Auto-granted (normal) permissions are shown as information only.
 */
@Composable
fun PermissionPromptScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var notificationsGranted by remember { mutableStateOf(isNotificationGranted(context)) }
    var dndGranted by remember { mutableStateOf(isDndAccessGranted(context)) }

    // Re-check the statuses after the user returns from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsGranted = isNotificationGranted(context)
        dndGranted = isDndAccessGranted(context)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted || isNotificationGranted(context)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("permission_prompt_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.perm_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.perm_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 1. Notifications (runtime permission, Android 13+). Asked through the system dialog.
        PermissionCard(
            title = stringResource(R.string.perm_notifications_title),
            description = stringResource(R.string.perm_notifications_desc),
            statusText = stringResource(
                if (notificationsGranted) R.string.perm_status_granted else R.string.perm_status_not_granted
            ),
            granted = notificationsGranted,
            testTag = "perm_notifications"
        ) {
            if (!notificationsGranted) {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.testTag("perm_notifications_allow")
                ) {
                    Text(stringResource(R.string.perm_action_allow))
                }
                OutlinedButton(
                    onClick = { context.startActivity(appSettingsIntent(context)) },
                    modifier = Modifier.testTag("perm_notifications_settings")
                ) {
                    Text(stringResource(R.string.perm_action_app_settings))
                }
            }
        }

        // 2. Do-not-disturb access (special access, optional). Granted in system settings, not a dialog.
        PermissionCard(
            title = stringResource(R.string.perm_dnd_title),
            description = stringResource(R.string.perm_dnd_desc),
            statusText = stringResource(
                if (dndGranted) R.string.perm_status_granted else R.string.perm_status_optional
            ),
            granted = dndGranted,
            testTag = "perm_dnd"
        ) {
            if (!dndGranted) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        }
                    },
                    modifier = Modifier.testTag("perm_dnd_settings")
                ) {
                    Text(stringResource(R.string.perm_action_open_settings))
                }
            }
        }

        // 3. Internet: granted automatically at install. Used only by the optional AI photo scan.
        PermissionCard(
            title = stringResource(R.string.perm_internet_title),
            description = stringResource(R.string.perm_internet_desc),
            statusText = stringResource(R.string.perm_status_automatic),
            granted = true,
            testTag = "perm_internet"
        ) {}

        // 4. Boot completed: granted automatically. Reschedules reminders after a reboot.
        PermissionCard(
            title = stringResource(R.string.perm_boot_title),
            description = stringResource(R.string.perm_boot_desc),
            statusText = stringResource(R.string.perm_status_automatic),
            granted = true,
            testTag = "perm_boot"
        ) {}

        Text(
            text = stringResource(R.string.perm_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("perm_continue_button")
        ) {
            Text(stringResource(R.string.perm_continue))
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    statusText: String,
    granted: Boolean,
    testTag: String,
    actions: @Composable () -> Unit
) {
    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            actions()
        }
    }
}

private fun isNotificationGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun isDndAccessGranted(context: Context): Boolean {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    return manager?.isNotificationPolicyAccessGranted == true
}

private fun appSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
