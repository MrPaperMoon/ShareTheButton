package mrpapermoon.customebutton.push

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Ask once after sign-in. A refusal leaves navigation available and is respected on subsequent starts. */
@Composable
internal fun NotificationPermission(scheduler: PushSyncScheduler) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scheduler.onResume() }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        scheduler.onResume()
    }
    LaunchedEffect(Unit) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val settings = context.getSharedPreferences("notification_permission", Context.MODE_PRIVATE)
        if (settings.getBoolean("requested", false)) return@LaunchedEffect
        // A permission already granted during an upgrade can later be revoked in Settings.
        settings.edit { putBoolean("requested", true) }
        if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(permission)
        }
    }
}
