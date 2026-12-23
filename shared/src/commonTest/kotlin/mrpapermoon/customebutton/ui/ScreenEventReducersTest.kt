package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.InvitationMessage
import mrpapermoon.customebutton.InvitationMessageShown
import mrpapermoon.customebutton.STBEvent
import mrpapermoon.customebutton.STBEventReducer
import mrpapermoon.customebutton.STBInternalEvent
import mrpapermoon.customebutton.STBState
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.domain.testPressData
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.ui.contacts.ContactListEvent
import mrpapermoon.customebutton.ui.contacts.ContactListEventReducer
import mrpapermoon.customebutton.ui.contacts.ContactListInternalEvent
import mrpapermoon.customebutton.ui.contacts.ContactListState
import mrpapermoon.customebutton.ui.home.HomeEvent
import mrpapermoon.customebutton.ui.home.HomeEventReducer
import mrpapermoon.customebutton.ui.home.HomeInternalEvent
import mrpapermoon.customebutton.ui.home.HomeViewState
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeEnterMode
import mrpapermoon.customebutton.ui.welcome.WelcomeEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeEventReducer
import mrpapermoon.customebutton.ui.welcome.WelcomeInternalEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeViewState

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenEventReducersTest {
    private val actor = TestActor()
    private val guest = WelcomeEvent.SignIn(WelcomeEnterMode.GUEST)

    @Test
    fun onlyTheOwnerPublishesTheResultAndTheActorSeesCommittedProgress() = runTest {
        var state = WelcomeViewState()
        var updates = 0
        val access = StateAccess(read = { state }, updateIf = { condition, transform ->
            val accepted = condition(state)
            if (accepted) {
                updates++
                state = transform(state)
            }
            accepted
        })
        val signIn = Actor { request ->
            flow {
                assertSame(guest, request)
                assertTrue(state.progress)
                assertEquals(1, updates)
                emit(WelcomeInternalEvent.SignedIn)
            }
        }
        val reducer = WelcomeEventReducer(access, signIn, backgroundScope)
        reducer(guest)
        runCurrent()
        assertTrue(state.entered)
        assertFalse(state.progress)
        assertEquals(2, updates)
    }

    @Test
    fun unrelatedEventsLeaveTheCurrentStateUntouched() = runTest {
        val initial = WelcomeViewState(error = UiError.Server)
        val state = TestState(initial)
        val reducer = WelcomeEventReducer(state.access, actor, backgroundScope)
        reducer(HomeEvent.ErrorShown)
        runCurrent()
        assertSame(initial, state.value)
        assertTrue(actor.requests.isEmpty())
    }

    @Test
    fun sessionResultsAndSnackbarAcknowledgementNeverStartAnActor() = runTest {
        val state = TestState(STBState())
        val reducer = STBEventReducer(state.access, actor, backgroundScope)
        reducer(STBEvent.Started)
        runCurrent()
        actor.reply(STBInternalEvent.SessionChanged(RegisteredAccount("guest")))
        runCurrent()
        assertEquals(true, state.value.isLoggedIn)
        actor.reply(STBInternalEvent.SessionFailed(UiError.Input))
        runCurrent()
        assertEquals(InvitationMessage.StateError, state.value.notice?.message)
        reducer(InvitationMessageShown)
        runCurrent()
        assertNull(state.value.notice)
        assertSame(STBEvent.Started, actor.requests.single())
    }

    @Test
    fun coldTapWaitsForTheRecipientAndStaleAcknowledgementCannotClearANewerPress() = runTest {
        val state = TestState(STBState())
        val reducer = STBEventReducer(state.access, actor, backgroundScope)
        val first = press(1)
        val second = press(2)
        val openFirst = NavigationEvent.NavigateTo(Screen.ButtonNotification(first))
        val openSecond = NavigationEvent.NavigateTo(Screen.ButtonNotification(second))
        reducer(STBEvent.Started)
        reducer(STBEvent.NotificationOpened(first.encode()))
        runCurrent()
        assertNull(state.value.isLoggedIn)
        assertNull(state.value.pendingNavigation)
        actor.reply(STBInternalEvent.SessionChanged(RegisteredAccount("guest", first.recipientId)))
        runCurrent()
        assertEquals(openFirst, state.value.pendingNavigation)
        assertEquals("buttonNotification/${first.id}", openFirst.screen.path)
        reducer(STBEvent.NotificationOpened(second.encode()))
        reducer(STBEvent.NavigationHandled(openFirst))
        reducer(STBEvent.NotificationOpened("malformed"))
        runCurrent()
        assertEquals(openSecond, state.value.pendingNavigation)
        reducer(STBEvent.NavigationHandled(openSecond))
        runCurrent()
        assertNull(state.value.pendingNavigation)
        assertNull(state.value.pendingPress)
        assertEquals(listOf<Event>(STBEvent.Started), actor.requests)
    }

    @Test
    fun wrongRecipientOrLogoutDiscardsTheTapEvenWhenItArrivedBeforeRestoration() = runTest {
        val state = TestState(STBState())
        val reducer = STBEventReducer(state.access, actor, backgroundScope)
        val press = press(1)
        reducer(STBEvent.Started)
        reducer(STBEvent.NotificationOpened(press.encode()))
        runCurrent()
        actor.reply(STBInternalEvent.SessionChanged(RegisteredAccount("guest", "wrong")))
        runCurrent()
        assertNull(state.value.pendingPress)
        reducer(STBEvent.NotificationOpened(press.encode()))
        runCurrent()
        assertNull(state.value.pendingPress)
        actor.reply(STBInternalEvent.SessionChanged(RegisteredAccount("another", press.recipientId)))
        runCurrent()
        assertNull(state.value.pendingPress)
        reducer(STBEvent.NotificationOpened(press.encode()))
        runCurrent()
        assertEquals(press, state.value.pendingPress)
        actor.reply(STBInternalEvent.SessionChanged(null))
        runCurrent()
        assertNull(state.value.pendingPress)
    }

    private fun press(index: Int) = checkNotNull(ButtonPress.parse(testPressData(index)))

    @Test
    fun welcomeAllowsRetryButRejectsUnsupportedAndRepeatedSignIn() = runTest {
        val state = TestState(WelcomeViewState())
        val reducer = WelcomeEventReducer(state.access, actor, backgroundScope)
        reducer(WelcomeEvent.SignIn(WelcomeEnterMode.GOOGLE_OAUTH))
        runCurrent()
        assertTrue(actor.requests.isEmpty())
        reducer(guest)
        runCurrent()
        val busy = state.value
        assertTrue(busy.progress)
        reducer(guest)
        runCurrent()
        assertSame(guest, actor.requests.single())
        actor.reply(WelcomeInternalEvent.Failed(UiError.Server))
        runCurrent()
        assertEquals(UiError.Server, state.value.error)
        reducer(guest)
        runCurrent()
        assertEquals(busy, state.value)
        actor.reply(WelcomeInternalEvent.SignedIn)
        runCurrent()
        assertTrue(state.value.entered)
        reducer(guest)
        runCurrent()
        assertEquals(2, actor.requests.size)
    }

    @Test
    fun onlyAcknowledgementClearsHomeError() = runTest {
        val error = TestState<UiError?>(null)
        val reducer = HomeEventReducer(TestState(HomeViewState()).access, error.access, actor, backgroundScope)
        reducer(HomeEvent.Started)
        runCurrent()
        actor.reply(HomeInternalEvent.Failed(UiError.Server))
        runCurrent()
        actor.reply(HomeInternalEvent.Loaded(emptyList()))
        runCurrent()
        reducer(HomeEvent.OnAppBarActionClick("id"))
        runCurrent()
        assertEquals(UiError.Server, error.value)
        reducer(HomeEvent.ErrorShown)
        runCurrent()
        assertNull(error.value)
    }

    @Test
    fun retryOnlyRestartsAFailedContactList() = runTest {
        val state = TestState<ContactListState>(ContactListState.Initial)
        val reducer = ContactListEventReducer(state.access, actor, backgroundScope)
        reducer(ContactListEvent.Started)
        reducer(ContactListEvent.Started)
        reducer(ContactListEvent.Refresh)
        reducer(ContactListEvent.Retry)
        runCurrent()
        assertSame(ContactListState.Loading, state.value)
        val people = listOf(Contact("1", "Alice"))
        actor.reply(ContactListInternalEvent.Loaded(people))
        runCurrent()
        assertEquals(ContactListState.Ready(people), state.value)
        reducer(ContactListEvent.Retry)
        runCurrent()
        assertSame(ContactListEvent.Started, actor.requests.single())
        reducer(ContactListEvent.Refresh)
        runCurrent()
        assertSame(ContactListEvent.Refresh, actor.requests.last())
        assertEquals(ContactListState.Ready(people, isRefreshing = true), state.value)
        actor.reply(ContactListInternalEvent.Failed(UiError.Server))
        runCurrent()
        reducer(ContactListEvent.Retry)
        runCurrent()
        assertSame(ContactListState.Loading, state.value)
        assertSame(ContactListEvent.Retry, actor.requests.last())
    }
}
