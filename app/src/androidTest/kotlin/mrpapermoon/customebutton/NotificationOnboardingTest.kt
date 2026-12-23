package mrpapermoon.customebutton

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import mrpapermoon.customebutton.push.NotificationOnboarding
import mrpapermoon.customebutton.ui.theme.STBTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NotificationOnboardingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun skipDoesNotRequestPermission() {
        showExplanation(onContinue = { error("Unexpected permission request") })
        text(R.string.notifications_skip).performClick()
        compose.runOnIdle { assertEquals(1, skipped) }
    }

    @Test
    fun requestFollowsExplicitConsent() {
        var requests = 0
        showExplanation(onContinue = { requests++ })
        compose.runOnIdle { assertEquals(0, requests) }
        text(R.string.notifications_continue).performClick()
        compose.runOnIdle {
            assertEquals(1, requests)
            assertEquals(0, skipped)
        }
    }

    private var skipped = 0

    private fun showExplanation(onContinue: () -> Unit) {
        compose.setContent {
            STBTheme {
                NotificationOnboarding(onContinue, onSkip = { skipped++ })
            }
        }
        text(R.string.notifications_description).assertIsDisplayed()
    }

    private fun text(id: Int) = compose.onNodeWithText(compose.activity.getString(id))
}
