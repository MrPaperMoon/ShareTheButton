package mrpapermoon.customebutton

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import dev.zacsweers.metro.createGraphFactory
import mrpapermoon.customebutton.di.viewModelFactory
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.qr.ZxingQrGenerator
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.ui.theme.STBTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TabNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val restoration = StateRestorationTester(compose)
    private val contacts = TestContacts()
    private val copied = mutableListOf<String>()
    private val shared = mutableListOf<String>()
    private val pendingPress = mutableStateOf<ButtonPress?>(null)
    private val account = mutableStateOf(RegisteredAccount("test", TEST_RECIPIENT))

    private fun screenFactory(): ViewModelProvider.Factory {
        val graph = createGraphFactory<TabNavigationTestGraph.Factory>().create(
            buttons = TestButtons(),
            contacts = contacts,
            qrGenerator = ZxingQrGenerator(),
            clipboard = { copied += it },
            shareInvitation = { shared += it },
            pressButton = { error("Unexpected button press") },
        )
        return graph.viewModelFactory()
    }

    private fun showTabs(modifier: Modifier = Modifier) {
        val factory = screenFactory()
        restoration.setContent { Tabs(factory, modifier) }
    }

    @Composable
    private fun Tabs(factory: ViewModelProvider.Factory, modifier: Modifier = Modifier) {
        Box(modifier) {
            STBTheme {
                val state = STBState(restored = true, account = account.value, pendingPress = pendingPress.value)
                STBNavigation(state.account, factory, state.pendingNavigation) {
                    pendingPress.value = null
                }
            }
        }
    }

    @Test
    fun changedRecipientCannotKeepReadingAnOpenNotification() {
        val press = checkNotNull(ButtonPress.parse(testPressData()))
        pendingPress.value = press
        showTabs()
        compose.onNodeWithText(press.message).assertIsDisplayed()
        compose.runOnIdle { account.value = RegisteredAccount("test", "different") }
        compose.onNodeWithText(press.message).assertDoesNotExist()
        text(R.string.my_buttons).assertIsDisplayed()
    }

    @Test
    fun tabsHaveNoUpButtonAndDisabledProfileDoesNotNavigate() {
        showTabs()
        text(R.string.nav_home).assertIsSelected()
        val titleStart = text(R.string.my_buttons).getUnclippedBoundsInRoot().left
        icon(R.string.back).assertDoesNotExist()
        text(R.string.nav_people).performClick()
        assertEquals(titleStart, text(R.string.my_people).getUnclippedBoundsInRoot().left)
        icon(R.string.back).assertDoesNotExist()
        text(R.string.nav_profile).assertIsNotEnabled().performTouchInput { click() }
        text(R.string.nav_people).assertIsSelected().performClick()
        back()
        text(R.string.nav_home).assertIsSelected()
        text(R.string.my_buttons).assertIsDisplayed()
    }

    @Test
    fun editorHidesTabsUntilBackReachesHome() {
        showTabs()
        icon(R.string.add_button).performClick()
        assertTabsHidden()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Hello")
        text(R.string.creator_next).performClick()
        text(R.string.select_button_color).assertIsDisplayed()
        compose.onNodeWithText("Hello").assertIsDisplayed()
        assertTabsHidden()
        back()
        text(R.string.button_name).assertIsDisplayed()
        text(R.string.creator_next).performClick()
        text(R.string.select_button_color).assertIsDisplayed()
        back()
        assertTabsHidden()
        back()
        text(R.string.my_buttons).assertIsDisplayed()
        text(R.string.nav_home).assertIsSelected()
    }

    @Test
    fun buttonInvitationHidesTabsAfterSavingAndWhenOpenedFromHome() {
        showTabs()
        createButton("Hello", "Wave")
        text(R.string.button_press_hint).assertIsDisplayed()
        assertTabsHidden()
        compose.onNodeWithText("Wave").assertIsDisplayed()
        back()
        text(R.string.my_buttons).assertIsDisplayed()
        text(R.string.nav_home).assertIsSelected()
        compose.onNodeWithText("Hello").performClick()
        text(R.string.button_press_hint).assertIsDisplayed()
        assertTabsHidden()
        icon(R.string.back).performClick()
        text(R.string.my_buttons).assertIsDisplayed()
        text(R.string.nav_home).assertIsSelected()
    }

    @Test
    fun eachCreatorOpensItsOwnButtonAndTheFirstCanBeReopened() {
        showTabs()
        createButton("Hello", "Wave")
        compose.onNodeWithText("Wave").assertIsDisplayed()
        back()
        createButton("Help", "Ping")
        compose.onNodeWithText("Ping").assertIsDisplayed()
        back()

        compose.onNodeWithText("Hello").performClick()
        compose.onNodeWithText("Wave").assertIsDisplayed()
    }

    @Test
    fun contactsRefreshOnceOnOpenAndOnEachReturnToTheScreen() {
        showTabs()
        text(R.string.nav_people).performClick()
        text(R.string.people_empty).assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, contacts.loads) }

        icon(R.string.share_contact).performClick()
        text(R.string.contact_invite_message).assertIsDisplayed()
        compose.runOnIdle { contacts.people = listOf(Contact("alice", "Alice")) }
        back()
        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, contacts.loads) }

        text(R.string.nav_home).performClick()
        text(R.string.nav_people).performClick()
        compose.runOnIdle { assertEquals(3, contacts.loads) }

        val scenario = compose.activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.runOnIdle { assertEquals(4, contacts.loads) }
    }

    @Test
    fun pullToRefreshWorksForEmptyAndPopulatedContacts() {
        showTabs()
        text(R.string.nav_people).performClick()
        text(R.string.people_empty).assertIsDisplayed()
        compose.runOnIdle { contacts.people = listOf(Contact("alice", "Alice")) }
        compose.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        compose.onNodeWithText("Alice").assertIsDisplayed()

        compose.runOnIdle { contacts.people = emptyList() }
        compose.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        text(R.string.people_empty).assertIsDisplayed()
        compose.runOnIdle { assertEquals(3, contacts.loads) }
    }

    @Test
    fun copyAndSharePassTheDisplayedContactLink() {
        showTabs()
        text(R.string.nav_people).performClick()
        icon(R.string.share_contact).performClick()
        val link = "customebutton://connect/id?name=Alex"
        compose.onNodeWithText(link).performScrollTo().assertIsDisplayed()
        text(R.string.share_button_copy).performScrollTo().performClick()
        icon(R.string.share_contact).performClick()
        compose.runOnIdle {
            assertEquals(listOf(link), copied)
            assertEquals(listOf(link), shared)
        }
    }

    @Test
    fun contactInvitationKeepsTabsHiddenAfterRestoreAndBackSelectsPeople() {
        showTabs()
        text(R.string.nav_people).performClick()
        icon(R.string.share_contact).performClick()
        text(R.string.contact_invite_message).assertIsDisplayed()
        assertTabsHidden()
        restoration.emulateSavedInstanceStateRestore()
        text(R.string.contact_invite_message).assertIsDisplayed()
        assertTabsHidden()
        icon(R.string.back).performClick()
        text(R.string.my_people).assertIsDisplayed()
        text(R.string.nav_people).assertIsSelected()
        text(R.string.nav_home).performClick()
        text(R.string.my_buttons).assertIsDisplayed()
    }

    @Test
    fun compactWindowKeepsHintClearOfFabAndLastFieldReachable() {
        showTabs(Modifier.requiredSize(320.dp, 568.dp))
        val hint = text(R.string.empty_description).getUnclippedBoundsInRoot()
        val add = icon(R.string.add_button)
        assertTrue(hint.bottom <= add.getUnclippedBoundsInRoot().top)
        add.performClick()
        compose.onAllNodes(hasSetTextAction())[2].performScrollTo().assertIsDisplayed()
    }

    private fun createButton(title: String, action: String) {
        icon(R.string.add_button).performClick()
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextInput(title)
        fields[1].performTextInput(action)
        fields[2].performTextInput("Hi")
        text(R.string.creator_next).performClick()
        text(R.string.creator_next).performClick()
        assertTabsHidden()
        text(R.string.creator_confirm).performClick()
    }

    private fun assertTabsHidden() {
        text(R.string.nav_home).assertDoesNotExist()
        text(R.string.nav_people).assertDoesNotExist()
        text(R.string.nav_profile).assertDoesNotExist()
    }

    private fun text(@StringRes id: Int) = compose.onNodeWithText(compose.activity.getString(id))

    private fun icon(@StringRes id: Int) = compose.onNodeWithContentDescription(compose.activity.getString(id))

    private fun back() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }
}
