package mrpapermoon.customebutton

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.flow.MutableStateFlow
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.di.viewModelFactory
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.entity.NotificationEntry
import mrpapermoon.customebutton.entity.NotificationPage
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.entity.UserProfile
import mrpapermoon.customebutton.qr.ZxingQrGenerator
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.AuthUser
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.NotificationHistoryRepository
import mrpapermoon.customebutton.repository.ProfilePatch
import mrpapermoon.customebutton.repository.ProfileRepository
import mrpapermoon.customebutton.repository.SessionRepository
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
    private var history = NotificationHistoryRepository { _, _ -> NotificationPage(emptyList()) }
    private val profiles = TestProfiles()
    private val copied = mutableListOf<String>()
    private val shared = mutableListOf<String>()

    private fun showTabs(modifier: Modifier = Modifier, signedIn: Boolean = true) {
        val account = TestAccount(signedIn)
        val graph = createGraphFactory<TabNavigationTestGraph.Factory>().create(
            auth = account,
            session = account,
            buttons = TestButtons(),
            contacts = contacts,
            history = history,
            profiles = profiles,
            qrGenerator = ZxingQrGenerator(),
            clipboard = { copied += it },
            shareInvitation = { shared += it },
            pressButton = { error("Unexpected button press") },
        )
        val factory = graph.viewModelFactory()
        restoration.setContent {
            Box(modifier) {
                STBTheme {
                    val root = viewModel<STBViewModel>(factory = factory)
                    val state by root.viewState.collectAsStateWithLifecycle()
                    if (state.restored) STBNavigation(state.accountId, factory)
                }
            }
        }
    }

    @Test
    fun allTabsHaveNoUpButtonAndBackSelectsHome() {
        showTabs()
        text(R.string.nav_home).assertIsSelected()
        val titleStart = text(R.string.my_buttons).getUnclippedBoundsInRoot().left
        icon(R.string.back).assertDoesNotExist()
        text(R.string.nav_people).performClick()
        assertEquals(titleStart, text(R.string.my_people).getUnclippedBoundsInRoot().left)
        icon(R.string.back).assertDoesNotExist()
        text(R.string.nav_profile).performClick()
        text(R.string.nav_profile).assertIsSelected().performClick()
        text(R.string.my_profile).assertIsDisplayed()
        icon(R.string.back).assertDoesNotExist()
        back()
        text(R.string.nav_home).assertIsSelected()
        text(R.string.my_buttons).assertIsDisplayed()
    }

    @Test
    fun explicitSkipDiscardsSetupDraftAndOpensHome() {
        val original = profiles.current.copy(setupCompleted = false)
        profiles.current = original
        showTabs()
        text(R.string.setup_profile).assertIsDisplayed()
        text(R.string.profile_continue).assertIsNotEnabled()
        text(R.string.welcome_tagline).assertExists()
        assertTabsHidden()
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Discard")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Discard").assertExists()
        compose.onNode(
            hasAnyAncestor(isDialog()) and hasText(compose.activity.getString(R.string.skip))
        ).performClick()
        text(R.string.nav_home).assertIsSelected()
        compose.runOnIdle {
            assertEquals(listOf(ProfilePatch(skip = true)), profiles.changes)
            assertEquals(original.copy(setupCompleted = true), profiles.current)
        }
    }

    @Test
    fun setupEditsAllFieldsAndOpensHomeBeforeProfile() {
        profiles.current = profiles.current.copy(
            name = "Guest 42a3b97102",
            avatar = Avatar(0xFFE1D5FF.toInt(), 0xFF443266.toInt(), "★"),
            setupCompleted = false,
        )
        showTabs(signedIn = false)
        text(R.string.welcome_tagline).assertIsDisplayed()
        text(R.string.skip).performClick()
        text(R.string.setup_profile).assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("A".repeat(17))
        text(R.string.profile_continue).assertIsNotEnabled()
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Alice")
        compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("Coffee ☕")
        icon(R.string.profile_edit_avatar).performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("🐱")
        icon(R.string.profile_background, 2).performScrollTo().performClick()
        icon(R.string.profile_foreground, 3).performScrollTo().performClick()
        text(R.string.profile_apply).performClick()
        text(R.string.profile_continue).performClick()
        text(R.string.nav_home).assertIsSelected()
        text(R.string.nav_profile).performClick()
        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.onNodeWithText("Coffee ☕").assertIsDisplayed()
        compose.runOnIdle {
            val avatar = Avatar(0xFFFFE1BC.toInt(), 0xFF753609.toInt(), "🐱")
            assertEquals(listOf(ProfilePatch("Alice", "Coffee ☕", avatar)), profiles.changes)
        }
    }

    @Test
    fun profileShowsBothDirectionsAndCanRetryOlderNotifications() {
        profiles.current = profiles.current.copy(
            name = "Камал", status = "Занят до обеда ☕", avatar = Avatar(0xFFE1D5FF.toInt(), 0xFF443266.toInt(), "♥"),
        )
        val now = System.currentTimeMillis()
        val incoming = NotificationEntry(3, true, "Аня", "Обед", "Встречаемся в кафе?", now)
        val outgoing = NotificationEntry(2, false, "Миша", "В пути", "Буду через пять минут", now - 900_000L)
        val older = NotificationEntry(1, true, "Саша", "Дома", "Я на месте", now - 86_400_000L)
        val requests = mutableListOf<Long?>()
        history = NotificationHistoryRepository { uid, before ->
            check(uid == "guest")
            requests += before
            when {
                before == null -> NotificationPage(listOf(incoming, outgoing), 2)
                requests.size == 2 -> throw RemoteDataException("Temporary failure")
                else -> NotificationPage(listOf(older))
            }
        }
        showTabs()
        compose.runOnIdle { assertTrue(requests.isEmpty()) }
        text(R.string.nav_profile).performClick()
        text(R.string.notification_history).assertIsDisplayed()
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToNode(hasText(incoming.message))
        compose.onNodeWithText(compose.activity.getString(R.string.notification_incoming, "Аня")).assertIsDisplayed()
        compose.onNodeWithText(incoming.message).assertIsDisplayed()
        list.performScrollToNode(hasText(outgoing.title))
        compose.onNodeWithText(compose.activity.getString(R.string.notification_outgoing, "Миша")).assertIsDisplayed()
        compose.onNodeWithText(outgoing.title).assertIsDisplayed()
        list.performScrollToNode(hasText(compose.activity.getString(R.string.notification_history_more)))
        text(R.string.notification_history_more).performClick()
        list.performScrollToNode(hasText(compose.activity.getString(R.string.retry)))
        text(R.string.error_server).assertIsDisplayed()
        compose.onNodeWithText(outgoing.title).assertIsDisplayed()
        text(R.string.retry).performClick()
        list.performScrollToNode(hasText(older.message))
        compose.onNodeWithText(older.message).assertIsDisplayed()
        text(R.string.notification_history_more).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(null, 2L, 2L), requests) }
    }

    @Test
    fun failedRefreshShowsRetryAboveSavedHistoryAndLeavesProfileEditable() {
        var requests = 0
        val entries = (30L downTo 1L).map { id ->
            NotificationEntry(id, true, "Александра 🌷", "Прогулка $id", "Встретимся в парке?", id)
        }
        history = NotificationHistoryRepository { _, _ ->
            if (++requests == 2) throw RemoteDataException("Temporary failure")
            NotificationPage(entries)
        }
        showTabs()
        text(R.string.nav_profile).performClick()
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToNode(hasText(entries.first().title))
        list.performScrollToNode(hasText(compose.activity.getString(R.string.my_profile)))
        list.performTouchInput { swipeDown() }
        list.performScrollToNode(hasText(compose.activity.getString(R.string.retry)))
        text(R.string.retry).assertIsDisplayed()
        list.performScrollToNode(hasText(entries.first().title))
        compose.onNodeWithText(entries.first().title).assertIsDisplayed()
        list.performScrollToNode(hasText("Alex"))
        icon(R.string.profile_edit_name).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Jo")
        text(R.string.profile_save).performClick()
        compose.onNodeWithText("Jo").assertIsDisplayed()
        list.performScrollToNode(hasText(compose.activity.getString(R.string.retry)))
        text(R.string.retry).performClick()
        text(R.string.error_server).assertDoesNotExist()
        list.performScrollToNode(hasText(entries.last().title))
        compose.onNodeWithText(entries.last().title).assertIsDisplayed()
        compose.runOnIdle { assertEquals(3, requests) }
    }

    @Test
    fun emptyHistoryRefreshesOnSwipeAndReturnToProfile() {
        var requests = 0
        history = NotificationHistoryRepository { _, _ ->
            requests++
            if (requests == 1) NotificationPage(emptyList())
            else NotificationPage(listOf(NotificationEntry(1, true, "Alice", "Wave", "Hey!", 1_000L)))
        }
        showTabs()
        text(R.string.nav_profile).performClick()
        text(R.string.notification_history_empty).assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() }
        compose.onNodeWithText("Hey!").assertIsDisplayed()
        text(R.string.nav_home).performClick()
        text(R.string.nav_profile).performClick()
        compose.onNodeWithText("Hey!").assertIsDisplayed()
        compose.runOnIdle { assertEquals(3, requests) }
    }

    @Test
    fun profileSavesOneFieldAtATimeAndSupportsCustomKeyboard() {
        showTabs()
        text(R.string.nav_profile).performClick()
        icon(R.string.profile_edit_name).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Discard")
        text(R.string.cancel).performClick()
        compose.onNodeWithText("Alex").assertExists()
        icon(R.string.profile_edit_name).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Камал")
        text(R.string.profile_save).performClick()
        compose.onNodeWithText("Камал").assertExists()
        icon(R.string.profile_edit_status).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Hello ")
        icon(R.string.profile_emoji).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("😃")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("😃").performClick()
        icon(R.string.profile_delete).performClick()
        compose.onNodeWithText("😄").performClick()
        text(R.string.profile_save).performClick()
        compose.onNodeWithText("Hello 😄").assertExists()
        icon(R.string.profile_edit_avatar).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("A")
        icon(R.string.profile_emoji).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("😃")).fetchSemanticsNodes().isNotEmpty() }
        icon(R.string.profile_icons).performClick()
        compose.onNodeWithText("♥").performClick()
        text(R.string.profile_save).performClick()
        compose.onNodeWithText("A♥").assertExists()
        compose.runOnIdle {
            assertEquals(
                listOf(
                    ProfilePatch(name = "Камал"),
                    ProfilePatch(status = "Hello 😄"),
                    ProfilePatch(avatar = Avatar(-1, -16777216, "A♥")),
                ),
                profiles.changes,
            )
        }
    }

    @Test
    fun legacyGuestNameCanBeShortenedOneCharacterAtATime() {
        profiles.current = profiles.current.copy(name = "Guest 123456789012")
        showTabs()
        text(R.string.nav_profile).performClick()
        icon(R.string.profile_edit_name).performClick()
        text(R.string.profile_save).assertIsNotEnabled()
        icon(R.string.profile_emoji).performClick()
        icon(R.string.profile_delete).performClick()
        text(R.string.profile_save).assertIsNotEnabled()
        icon(R.string.profile_delete).performClick()
        text(R.string.profile_save).performClick()
        compose.onNodeWithText("Guest 1234567890").assertIsDisplayed()
        compose.runOnIdle { assertEquals("Guest 1234567890", profiles.current.name) }
    }

    @Test
    fun profileErrorKeepsStatusDraftForRetryAndDeletingAnEmojiRemovesTheWholeFamily() {
        showTabs()
        text(R.string.nav_profile).performClick()
        icon(R.string.profile_edit_status).performClick()
        val family = "👨‍👩‍👧‍👦"
        val field = compose.onNode(hasSetTextAction())
        field.performTextReplacement("x".repeat(47) + family)
        field.performTextInput("!")
        field.performTextInput("\n")
        compose.onNodeWithText("x".repeat(47) + family).assertExists()
        icon(R.string.profile_emoji).performClick()
        icon(R.string.profile_delete).performClick()
        compose.onNodeWithText("x".repeat(47)).assertExists()
        icon(R.string.profile_keyboard).performClick()
        field.performTextReplacement("Retry me")
        profiles.rejectNext = true
        text(R.string.profile_save).performClick()
        text(R.string.error_server).assertIsDisplayed()
        compose.onNodeWithText("Retry me").assertExists()
        text(R.string.profile_save).performClick()
        text(R.string.my_profile).assertIsDisplayed()
        compose.runOnIdle { assertEquals("Retry me", profiles.current.status) }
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

    private fun icon(@StringRes id: Int, index: Int) =
        compose.onNodeWithContentDescription(compose.activity.getString(id) + " " + index)

    private fun back() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    private class TestAccount(signedIn: Boolean) : AuthRepository, SessionRepository {
        override val userIds = MutableStateFlow(if (signedIn) "guest" else null)
        override val currentUser: AuthUser? get() = userIds.value?.let { AuthUser(it, null) }
        private val registered = MutableStateFlow(userIds.value)

        override suspend fun signInAnonymously(): AuthUser {
            userIds.value = "guest"
            return checkNotNull(currentUser)
        }

        override suspend fun signInWithGoogle(idToken: String) = error("Unexpected Google sign-in")
        override suspend fun getIdToken(userId: String) = "test-$userId"
        override fun signOut() { userIds.value = null }
        override fun activeUserIds() = registered
        override suspend fun markRegistered(userId: String) { registered.value = userId }
    }

    private class TestProfiles : ProfileRepository {
        var current = UserProfile("Alex", "", Avatar(-1, -16777216, "★"), true)
        val changes = mutableListOf<ProfilePatch>()
        var rejectNext = false

        override suspend fun load(accountId: String) = current

        override suspend fun update(accountId: String, patch: ProfilePatch): UserProfile {
            if (rejectNext) {
                rejectNext = false
                throw RemoteDataException("Temporary failure")
            }
            changes += patch
            current = UserProfile(
                patch.name ?: current.name, patch.status ?: current.status, patch.avatar ?: current.avatar, true
            )
            return current
        }
    }

    private class TestContacts : ContactRepository {
        var people = emptyList<Contact>()
        var loads = 0
            private set

        override suspend fun contacts(): List<Contact> {
            loads++
            return people
        }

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
