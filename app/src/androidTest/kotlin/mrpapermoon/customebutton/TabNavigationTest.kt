package mrpapermoon.customebutton

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.ZxingQrGenerator
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TabNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val restoration = StateRestorationTester(compose)

    private fun showTabs(modifier: Modifier = Modifier) {
        val buttons = TestButtons()
        val contacts = TestContacts()
        val factory = viewModelFactory {
            initializer { HomeViewModel(buttons) }
            initializer { CreateButtonViewModel(buttons) }
            initializer { ContactListViewModel(contacts) }
            initializer { ContactInviteViewModel(contacts, ZxingQrGenerator(), {}, {}) }
            initializer {
                ShareButtonViewModel(
                    buttons, checkNotNull(createSavedStateHandle()["buttonId"]), {}, {}, ZxingQrGenerator(),
                    pressButton = { error("Unexpected button press") },
                )
            }
        }
        restoration.setContent {
            Box(modifier) {
                CustomeButtonTheme { CustomeButtonNavigation(isLoggedIn = true, factory = factory) }
            }
        }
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
        assertTabsHidden()
        back()
        text(R.string.my_buttons).assertIsDisplayed()
        text(R.string.nav_home).assertIsSelected()
    }

    @Test
    fun buttonInvitationHidesTabsAfterSavingAndWhenOpenedFromHome() {
        showTabs()
        icon(R.string.add_button).performClick()
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Hello")
        fields[1].performTextInput("Wave")
        fields[2].performTextInput("Hi")
        text(R.string.creator_next).performClick()
        text(R.string.creator_next).performClick()
        assertTabsHidden()
        text(R.string.creator_confirm).performClick()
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

    private class TestContacts : ContactRepository {
        override fun contacts() = flowOf(emptyList<Contact>())
        override suspend fun myContact() = Contact("id", "Alex")
        override suspend fun connect(person: Contact) = error("Unexpected invitation")
    }

    private class TestButtons : ButtonRepository {
        override val buttons = MutableStateFlow(emptyList<SharedButton>())
        override suspend fun load() = Unit
        override suspend fun get(id: String) = buttons.value.first { it.id == id }.toEntity()
        override suspend fun add(button: ButtonEntity) {
            buttons.value += button.toButton()
        }

        override suspend fun join(buttonId: String, buttonName: String) = error("Unexpected invitation")
    }
}
