package mrpapermoon.customebutton

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingInvitationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun view(path: String) = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("customebutton://$path"),
        instrumentation.targetContext,
        CustomButtonActivity::class.java,
    )

    private fun CustomButtonActivity.currentNotice() =
        ViewModelProvider(this)[SharedViewModel::class.java].viewState.value.notice?.message

    @Test
    fun onCreateForwardsLinkOnlyOnFirstCreation() {
        // Read before Compose acknowledges the notice. Invalid links never call a live backend.
        val notices = mutableListOf<InvitationMessage?>()
        val monitor = ActivityLifecycleMonitorRegistry.getInstance()
        val callback = ActivityLifecycleCallback { activity, stage ->
            if (activity is CustomButtonActivity && stage == Stage.CREATED) {
                notices += activity.currentNotice()
            }
        }
        monitor.addLifecycleCallback(callback)
        try {
            ActivityScenario.launch<CustomButtonActivity>(view("join/bad-id?name=A")).use { scenario ->
                val deadline = android.os.SystemClock.elapsedRealtime() + 12_000
                var pending = true
                while (pending && android.os.SystemClock.elapsedRealtime() < deadline) {
                    scenario.onActivity { pending = it.currentNotice() != null }
                    if (pending) android.os.SystemClock.sleep(50)
                }
                assertEquals(false, pending)
                scenario.recreate()
                assertEquals(listOf(InvitationMessage.InvalidButton, null), notices)
            }
        } finally {
            monitor.removeLifecycleCallback(callback)
        }
    }

    @Test
    fun onNewIntentForwardsOnlyViewLinksToExistingActivity() {
        ActivityScenario.launch(CustomButtonActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val launchIntent = activity.intent
                val link = view("connect/uid?name=A&name=B")
                try {
                    instrumentation.callActivityOnNewIntent(activity, Intent(link).setAction(Intent.ACTION_SEND))
                    assertNull(activity.currentNotice())
                    instrumentation.callActivityOnNewIntent(activity, link)
                    assertEquals(InvitationMessage.InvalidContact, activity.currentNotice())
                } finally {
                    // ActivityScenario matches lifecycle callbacks against the launch intent.
                    activity.intent = launchIntent
                }
            }
        }
    }
}
