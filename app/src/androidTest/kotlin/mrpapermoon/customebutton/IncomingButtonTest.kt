package mrpapermoon.customebutton

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.push.ButtonNotifications
import mrpapermoon.customebutton.push.buttonNotificationTap
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.repository.SessionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class IncomingButtonTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val session = object : SessionRepository {
        override fun activeAccounts() = flowOf(RegisteredAccount("test", TEST_RECIPIENT))
        override suspend fun markRegistered(userId: String, contactId: String) = error("Unexpected sign-in")
    }

    @Test
    fun launcherCannotInjectAPress() {
        val press = checkNotNull(ButtonPress.parse(testPressData()))
        val forged = Intent(context, STBActivity::class.java)
            .putExtra("button_press", press.encode())
        assertNull(forged.buttonNotificationTap())
    }

    @Before
    fun grantNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName, Manifest.permission.POST_NOTIFICATIONS,
            )
        }
    }

    @Test
    fun notificationStartsTheActivityAndOpensTheMessageAfterSessionRestoration() = runBlocking<Unit> {
        val notifications = ButtonNotifications(context, session)
        val data = testPressData()
        val monitor = ActivityLifecycleMonitorRegistry.getInstance()
        val restore = CompletableDeferred<Unit>()
        val coldSession = object : SessionRepository by session {
            override fun activeAccounts() = session.activeAccounts().onStart { restore.await() }
        }
        val factory = viewModelFactory {
            initializer { STBViewModel(STBActor(coldSession, TestButtons(), TestContacts())) }
        }
        val created = CompletableDeferred<STBActivity>()
        val callback = ActivityLifecycleCallback { activity, stage ->
            if (activity is STBActivity) {
                // Supply a local, delayed session before the activity handles its launch intent.
                if (stage == Stage.PRE_ON_CREATE) ViewModelProvider(activity, factory)[STBViewModel::class.java]
                if (stage == Stage.CREATED) created.complete(activity)
            }
        }
        ActivityScenario.launch(ComponentActivity::class.java).use {
            monitor.addLifecycleCallback(callback)
            try {
                notifications.receive(data)
                withTimeout(5_000) { while (posted().isEmpty()) delay(50) }
                posted().single().contentIntent.send()
                val activity = withTimeout(5_000) { created.await() }
                val press = checkNotNull(ButtonPress.parse(data))
                instrumentation.runOnMainSync {
                    val vm = ViewModelProvider(activity)[STBViewModel::class.java]
                    assertEquals(press, vm.viewState.value.pendingPress)
                    assertNull(vm.viewState.value.account)
                }
                restore.complete(Unit)
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasText(press.message)).fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithText(press.sender.name).assertIsDisplayed()
                compose.onNodeWithText(press.title).assertIsDisplayed()
                compose.onNodeWithText(press.message).assertIsDisplayed()
            } finally {
                monitor.removeLifecycleCallback(callback)
                if (created.isCompleted) {
                    val activity = created.await()
                    instrumentation.runOnMainSync { activity.finish() }
                }
                notifications.clearOtherAccounts(null)
            }
        }
    }

    @Test
    fun notificationsArePrivateDistinctAndOpenTheOriginalPayloadInTheRunningActivity() = runBlocking {
        val first = testPressData() + mapOf("icon" to "work", "sentAt" to "1800000000123")
        val second = testPressData(2, "Bob", "Hey!")
        val notifications = ButtonNotifications(context, session)
        ActivityScenario.launch(STBActivity::class.java).use { scenario ->
            lateinit var launchIntent: Intent
            scenario.onActivity { launchIntent = it.intent }
            try {
                notifications.receive(testPressData(3) + ("recipientId" to first.getValue("senderId")))
                notifications.receive(first)
                notifications.receive(first)
                notifications.receive(second)
                withTimeout(5_000) { while (posted().size < 2) delay(50) }
                val posted = posted()
                assertEquals(2, posted.size)
                val alice = posted.single { it.extras.getString(Notification.EXTRA_TITLE) == "Alice" }
                val bob = posted.single { it.extras.getString(Notification.EXTRA_TITLE) == "Bob" }
                assertEquals(Notification.VISIBILITY_PRIVATE, alice.visibility)
                assertEquals(R.drawable.ic_button_work, alice.smallIcon.resId)
                assertEquals(1_800_000_000_123L, alice.`when`)
                assertEquals(R.drawable.ic_button_message, bob.smallIcon.resId)
                assertEquals(first["notificationText"], alice.extras.getString(Notification.EXTRA_TEXT))
                assertNotEquals(alice.contentIntent, bob.contentIntent)
                for ((notification, data) in listOf(alice to first, bob to second)) {
                    notification.contentIntent.send()
                    withTimeout(5_000) {
                        var tap: STBEvent.NotificationOpened? = null
                        while (tap == null) {
                            delay(50)
                            scenario.onActivity {
                                tap = it.intent.buttonNotificationTap()
                                it.intent = launchIntent
                            }
                        }
                        assertEquals(ButtonPress.parse(data), ButtonPress.decode(checkNotNull(tap).payload))
                    }
                }
                notifications.clearOtherAccounts(null)
                withTimeout(5_000) { while (posted().isNotEmpty()) delay(50) }
            } finally {
                scenario.onActivity { it.intent = launchIntent }
                notifications.clearOtherAccounts(null)
            }
        }
    }

    private fun posted() = manager.activeNotifications
        .map { it.notification }
        .filter { it.channelId == "button_presses" }
}
