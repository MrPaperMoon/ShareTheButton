package mrpapermoon.customebutton.push

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.first
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.STBEvent
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.ui.theme.drawableRes

private const val CHANNEL = "button_presses"
private const val NOTIFICATION_ID = 1
private const val TAG_PREFIX = "button:"
private const val TAP_ALIAS = "mrpapermoon.customebutton.push.OpenButton"
private const val PAYLOAD = "button_press"

/** Ignore extras sent to the exported launcher or to an invitation deep link. */
internal fun Intent.buttonNotificationTap(): STBEvent.NotificationOpened? {
    if (component?.className != TAP_ALIAS) return null
    return getStringExtra(PAYLOAD)?.let(STBEvent::NotificationOpened)
}

@Inject
@SingleIn(AppScope::class)
class ButtonNotifications(
    private val context: Context,
    private val session: SessionRepository,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.button_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
    }

    internal val enabled: Boolean
        get() = manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    internal suspend fun receive(data: Map<String, String>) {
        val press = ButtonPress.parse(data) ?: return
        if (!enabled || session.activeAccounts().first()?.contactId != press.recipientId) return
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val tag = "$TAG_PREFIX${press.recipientId}:${press.id}"
        manager.notify(tag, NOTIFICATION_ID, buildNotification(press))
    }

    private fun contentIntent(press: ButtonPress): PendingIntent {
        val intent = Intent().apply {
            setClassName(context, TAP_ALIAS)
            identifier = press.id
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PAYLOAD, press.encode())
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT,
        )
    }

    private fun buildNotification(press: ButtonPress): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(press.icon.drawableRes)
            .setColor(press.color)
            .setContentTitle(press.sender.name)
            .setSubText(press.title)
            .setContentText(press.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(press.message))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(press))
        press.sentAt?.let(builder::setWhen)
        return builder.build()
    }

    internal fun clearOtherAccounts(recipientId: String?) {
        for (notification in manager.activeNotifications) {
            val tag = notification.tag ?: continue
            if (tag.startsWith(TAG_PREFIX) && !tag.startsWith("$TAG_PREFIX$recipientId:")) {
                manager.cancel(tag, notification.id)
            }
        }
    }
}
