package mrpapermoon.customebutton.push

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.repository.RegisteredAccount

/** Ask once per installation after sign-in. Returning from Settings can change device registration. */
@Composable
internal fun NotificationPermission(account: RegisteredAccount?, notifications: ButtonNotifications) {
    LaunchedEffect(account?.contactId) {
        notifications.clearOtherAccounts(account?.contactId)
    }
    if (account == null) return

    val context = LocalContext.current
    var enabled by remember { mutableStateOf(notifications.enabled) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        enabled = notifications.enabled
    }
    LaunchedEffect(account.userId, enabled) {
        enqueuePushTokenSync(context)
    }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val permission = Manifest.permission.POST_NOTIFICATIONS
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        enabled = notifications.enabled
    }
    val settings = remember { context.getSharedPreferences("notification_permission", Context.MODE_PRIVATE) }
    var requested by remember { mutableStateOf(settings.getBoolean("requested", false)) }
    if (requested) return

    val finishOnboarding: () -> Unit = {
        settings.edit { putBoolean("requested", true) }
        requested = true
    }

    if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
        // Honor later revocation in Settings, including for grants carried over from an upgrade.
        LaunchedEffect(Unit) { finishOnboarding() }
    } else {
        NotificationOnboarding(
            onContinue = {
                finishOnboarding()
                launcher.launch(permission)
            },
            onSkip = finishOnboarding,
        )
    }
}

@Composable
internal fun NotificationOnboarding(onContinue: () -> Unit, onSkip: () -> Unit) {
    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text(stringResource(R.string.notifications_title)) },
        text = { Text(stringResource(R.string.notifications_description)) },
        confirmButton = {
            TextButton(onClick = onContinue) { Text(stringResource(R.string.notifications_continue)) }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text(stringResource(R.string.notifications_skip)) }
        },
    )
}
