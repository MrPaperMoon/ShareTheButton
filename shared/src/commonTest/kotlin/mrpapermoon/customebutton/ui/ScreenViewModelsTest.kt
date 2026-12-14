package mrpapermoon.customebutton.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.DeepLinkReceived
import mrpapermoon.customebutton.FakeAuth
import mrpapermoon.customebutton.InvitationMessage
import mrpapermoon.customebutton.InvitationMessageShown
import mrpapermoon.customebutton.SharedViewModel
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.ui.contacts.ContactListEvent
import mrpapermoon.customebutton.ui.contacts.ContactListState
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonEvent
import mrpapermoon.customebutton.ui.create.CreateButtonStep
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeEnterMode
import mrpapermoon.customebutton.ui.welcome.WelcomeEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.usecase.SignInUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private var nextKey = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun fill(vm: CreateButtonViewModel) {
        vm.onEvent(DraftButtonEvent.TitleChanged(" Miss you "))
        vm.onEvent(DraftButtonEvent.ActionChanged("SOS"))
        vm.onEvent(CreateButtonEvent.SelectStep(CreateButtonStep.Confirm))
        vm.onEvent(DraftButtonEvent.NotificationChanged("I miss you!"))
    }

    @Test
    fun draftEditsDoNotEmitWizardStateAndChangingStepsKeepsTheDraft() = runTest(dispatcher) {
        val vm = retain(CreateButtonViewModel(FakeButtons()))
        val initial = vm.viewState.value
        val emissions = mutableListOf<CreateButtonViewState>()
        backgroundScope.launch { vm.viewState.collect { emissions += it } }
        runCurrent()

        vm.onEvent(DraftButtonEvent.TitleChanged(" Miss you "))
        vm.onEvent(DraftButtonEvent.ActionChanged("SOS"))
        vm.onEvent(DraftButtonEvent.NotificationChanged("I miss you!"))
        vm.onEvent(DraftButtonEvent.ColorChanged(42))
        runCurrent()
        assertEquals(listOf(initial), emissions)
        val edited = validDraft().copy(color = 42)
        assertEquals(edited, vm.draftState.value)

        vm.onEvent(CreateButtonEvent.Next)
        runCurrent()
        assertEquals(listOf(initial, initial.copy(step = CreateButtonStep.Color)), emissions)
        assertEquals(edited, vm.draftState.value)
    }

    @Test
    fun savesOnceAndCompletesOnlyAfterSuccess() = runTest(dispatcher) {
        val repository = FakeButtons()
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = retain(CreateButtonViewModel(repository))
        fill(vm)
        vm.onEvent(CreateButtonEvent.Save)
        vm.onEvent(CreateButtonEvent.Save)
        vm.onEvent(DraftButtonEvent.TitleChanged("Too late"))
        runCurrent()
        assertEquals(validDraft(), vm.draftState.value)
        assertFalse(vm.viewState.value.enabled)
        assertNull(vm.viewState.value.createdButtonId)
        assertEquals(1, repository.calls)
        gate.complete(Unit)
        runCurrent()
        assertNotNull(vm.viewState.value.createdButtonId)
        assertEquals("_Miss_you_", repository.buttons.value.single().title)
    }

    @Test
    fun failedSaveKeepsDraftForRetry() = runTest(dispatcher) {
        val repository = FakeButtons().apply { fail = true }
        val vm = retain(CreateButtonViewModel(repository))
        fill(vm)
        vm.onEvent(CreateButtonEvent.Save)
        runCurrent()
        assertNull(vm.viewState.value.createdButtonId)
        assertEquals(validDraft(), vm.draftState.value)
        assertNotNull(vm.viewState.value.error)
        repository.fail = false
        vm.onEvent(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(1, repository.buttons.value.size)
        assertNull(vm.viewState.value.error)
    }

    @Test
    fun invalidDraftDoesNotSaveAndNewCreatorStartsEmpty() = runTest(dispatcher) {
        val repository = FakeButtons()
        val vm = retain(CreateButtonViewModel(repository))
        fill(vm)
        vm.onEvent(DraftButtonEvent.TitleChanged(""))
        vm.onEvent(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(0, repository.calls)
        assertEquals(UiError.Input, vm.viewState.value.error)
        vm.onEvent(DraftButtonEvent.TitleChanged("Fixed"))
        assertNull(vm.viewState.value.error)
        val reopened = retain(CreateButtonViewModel(repository))
        assertEquals("", reopened.draftState.value.title)
    }

    @Test
    fun guestEntryIsPersistedAndUpdatesState() = runTest(dispatcher) {
        val session = FakeSession()
        val vm = retain(WelcomeViewModel(SignInUseCase(FakeAuth(), FakeContacts(), session)))
        runCurrent()
        vm.onEvent(WelcomeEvent.SignIn(WelcomeEnterMode.GUEST))
        runCurrent()
        assertEquals("guest", session.activeUserIds().value)
        assertTrue(vm.viewState.value.entered)
    }

    @Test
    fun guestRegistrationFailureShowsServerMessageAndAllowsRetry() = runTest(dispatcher) {
        val contacts = object : ContactRepository by FakeContacts() {
            override suspend fun myContact(): Contact = throw RemoteDataException("Profile unavailable")
        }
        val vm = retain(WelcomeViewModel(SignInUseCase(FakeAuth(), contacts, FakeSession())))
        val enter = WelcomeEvent.SignIn(WelcomeEnterMode.GUEST)
        repeat(2) {
            vm.onEvent(enter)
            assertNull(vm.viewState.value.error)
            runCurrent()
            assertEquals(UiError.Server, vm.viewState.value.error)
            assertFalse(vm.viewState.value.progress)
            assertFalse(vm.viewState.value.entered)
        }
    }

    @Test
    fun startupFailureReleasesSplashAndReportsStateError() = runTest(dispatcher) {
        var attempts = 0
        val session = object : SessionRepository by FakeSession() {
            override fun activeUserIds() = flow {
                if (++attempts == 1) error("Unavailable")
                emit("guest")
            }
        }
        val vm = retain(SharedViewModel(session, FakeButtons(), FakeContacts()))
        runCurrent()
        assertEquals(false, vm.viewState.value.isLoggedIn)
        assertEquals(InvitationMessage.StateError, vm.viewState.value.notice?.message)
        vm.onEvent(InvitationMessageShown)
        assertNull(vm.viewState.value.notice)
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(true, vm.viewState.value.isLoggedIn)
    }

    @Test
    fun homeReflectsRepository() = runTest(dispatcher) {
        val repository = FakeButtons()
        val vm = retain(HomeViewModel(repository))
        runCurrent()
        val button = SharedButton("id", 0xFF9DE0C3.toInt(), "Title", "Action", "Notice")
        repository.buttons.value = listOf(button)
        runCurrent()
        assertEquals(listOf(button), vm.viewState.value.buttons)
    }

    @Test
    fun startupWaitsForSessionAndSelectsReturningUser() = runTest(dispatcher) {
        val gate = CompletableDeferred<Boolean>()
        val session = object : SessionRepository {
            override fun activeUserIds() = flow { emit(if (gate.await()) "guest" else null) }
            override suspend fun markRegistered(userId: String) = Unit
        }
        val vm = retain(SharedViewModel(session, FakeButtons(), FakeContacts()))
        runCurrent()
        assertNull(vm.viewState.value.isLoggedIn)
        gate.complete(true)
        runCurrent()
        assertEquals(true, vm.viewState.value.isLoggedIn)
    }

    @Test
    fun newSessionStartsAtWelcome() = runTest(dispatcher) {
        val vm = retain(SharedViewModel(FakeSession(), FakeButtons(), FakeContacts()))
        runCurrent()
        assertEquals(false, vm.viewState.value.isLoggedIn)
    }

    @Test
    fun welcomeDoesNotReadSession() = runTest(dispatcher) {
        val session = object : SessionRepository {
            override fun activeUserIds() = error("Welcome must not read session")
            override suspend fun markRegistered(userId: String) = Unit
        }
        val vm = retain(WelcomeViewModel(SignInUseCase(FakeAuth(), FakeContacts(), session)))
        runCurrent()
        assertFalse(vm.viewState.value.entered)
        vm.onEvent(WelcomeEvent.SignIn(WelcomeEnterMode.GUEST))
        runCurrent()
        assertTrue(vm.viewState.value.entered)
    }

    @Test
    fun clearingViewModelCancelsStartupRead() = runTest(dispatcher) {
        var cancelled = false
        val session = object : SessionRepository {
            override fun activeUserIds() = flow<String?> {
                try {
                    kotlinx.coroutines.awaitCancellation()
                } finally {
                    cancelled = true
                }
            }

            override suspend fun markRegistered(userId: String) = Unit
        }
        val vm = retain(SharedViewModel(session, FakeButtons(), FakeContacts()))
        runCurrent()
        store.clear()
        runCurrent()
        assertTrue(cancelled)
        assertNull(vm.viewState.value.isLoggedIn)
    }

    @Test
    fun incomingInvitationWaitsForLoginAndIsHandledOnce() = runTest(dispatcher) {
        val session = FakeSession()
        val contacts = FakeContacts()
        val vm = retain(SharedViewModel(session, FakeButtons(), contacts))
        val peer = Contact("uid", "Alice")
        vm.onEvent(DeepLinkReceived("customebutton://connect/uid?name=Alice"))
        vm.onEvent(DeepLinkReceived("customebutton://connect/uid?name=%41lice"))
        runCurrent()
        assertTrue(contacts.connected.isEmpty())
        session.markRegistered("guest")
        runCurrent()
        assertEquals(listOf(peer), contacts.connected)
        assertEquals(InvitationMessage.ContactAdded, vm.viewState.value.notice?.message)
        vm.onEvent(InvitationMessageShown)
        assertNull(vm.viewState.value.notice?.message)
        assertTrue(vm.viewState.value.pending.isEmpty())
    }

    @Test
    fun queuedInvitationsWithSameOutcomeProduceSeparateNotices() = runTest(dispatcher) {
        val session = FakeSession().apply { markRegistered("guest") }
        val contacts = FakeContacts()
        val vm = retain(SharedViewModel(session, FakeButtons(), contacts))
        val first = Contact("first", "Alice")
        val second = Contact("second", "Bob")
        vm.onEvent(DeepLinkReceived("customebutton://connect/first?name=Alice"))
        vm.onEvent(DeepLinkReceived("customebutton://connect/second?name=Bob"))
        runCurrent()
        val notice = assertNotNull(vm.viewState.value.notice)
        assertEquals(listOf(first), contacts.connected)
        vm.onEvent(InvitationMessageShown)
        runCurrent()
        assertEquals(listOf(first, second), contacts.connected)
        val next = assertNotNull(vm.viewState.value.notice)
        assertEquals(notice.message, next.message)
        assertTrue(notice !== next)
    }

    @Test
    fun joinUsesDecodedNameAndButtonId() = runTest(dispatcher) {
        val session = FakeSession().apply { markRegistered("guest") }
        val buttons = FakeButtons()
        val vm = retain(SharedViewModel(session, buttons, FakeContacts()))
        val id = "123e4567-e89b-42d3-a456-426614174000"
        vm.onEvent(DeepLinkReceived("customebutton://join/$id?name=A%20%26%20B"))
        runCurrent()
        assertEquals(listOf(id to "A & B"), buttons.joined)
        assertEquals(InvitationMessage.ButtonAdded, vm.viewState.value.notice?.message)
    }

    @Test
    fun invalidInvitationsShowFeedbackWithoutLoginAndUnrelatedLinksAreIgnored() = runTest(dispatcher) {
        val contacts = FakeContacts()
        val buttons = FakeButtons()
        val vm = retain(SharedViewModel(FakeSession(), buttons, contacts))
        runCurrent()
        val initial = vm.viewState.value
        vm.onEvent(DeepLinkReceived("https://connect/uid?name=Alice"))
        assertEquals(initial, vm.viewState.value)
        vm.onEvent(DeepLinkReceived("customebutton://join/bad-id?name=Alice"))
        runCurrent()
        assertEquals(InvitationMessage.InvalidButton, vm.viewState.value.notice?.message)
        vm.onEvent(InvitationMessageShown)
        vm.onEvent(DeepLinkReceived("customebutton://connect/uid?name=A&name=B"))
        runCurrent()
        assertEquals(InvitationMessage.InvalidContact, vm.viewState.value.notice?.message)
        assertTrue(contacts.connected.isEmpty())
        assertTrue(buttons.joined.isEmpty())
    }

    @Test
    fun contactListRetriesOnlyAfterFailure() = runTest(dispatcher) {
        var attempts = 0
        val people = listOf(Contact("first", "Alice"))
        val repository = object : ContactRepository by FakeContacts() {
            override fun contacts() = flow {
                if (++attempts == 1) error("Offline")
                emit(people)
            }
        }
        val vm = retain(ContactListViewModel(repository))
        backgroundScope.launch { vm.viewState.collect {} }
        runCurrent()
        assertEquals(ContactListState.Failed(UiError.State), vm.viewState.value)
        vm.onEvent(ContactListEvent.Retry)
        runCurrent()
        assertEquals(ContactListState.Ready(people), vm.viewState.value)
        vm.onEvent(ContactListEvent.Retry)
        runCurrent()
        assertEquals(2, attempts)
    }

    @Test
    fun guestEntryIgnoresDoubleTapAndCanRetryAfterFailure() = runTest(dispatcher) {
        var attempts = 0
        val session = object : SessionRepository {
            override fun activeUserIds() = MutableStateFlow<String?>(null)
            override suspend fun markRegistered(userId: String) {
                if (++attempts == 1) error("Offline")
            }
        }
        val vm = retain(WelcomeViewModel(SignInUseCase(FakeAuth(), FakeContacts(), session)))
        val enter = WelcomeEvent.SignIn(WelcomeEnterMode.GUEST)
        vm.onEvent(enter)
        vm.onEvent(enter)
        assertTrue(vm.viewState.value.progress)
        runCurrent()
        assertEquals(1, attempts)
        assertFalse(vm.viewState.value.progress)
        assertFalse(vm.viewState.value.entered)
        assertEquals(UiError.State, vm.viewState.value.error)
        vm.onEvent(WelcomeEvent.ErrorShown)
        assertNull(vm.viewState.value.error)
        vm.onEvent(enter)
        runCurrent()
        assertTrue(vm.viewState.value.entered)
        assertEquals(2, attempts)
    }

    private fun <T : ViewModel> retain(viewModel: T): T =
        viewModel.also { store.put((nextKey++).toString(), it) }

    private fun validDraft() =
        ButtonUiState(0xFFF4A7C1.toInt(), "_Miss_you_", "SOS", "I_miss_you!")

    private class FakeButtons : ButtonRepository {
        override val buttons = MutableStateFlow<List<SharedButton>>(emptyList())
        var calls = 0
        var fail = false
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun get(id: String): ButtonEntity? = buttons.value.find { it.id == id }?.toEntity()
        override suspend fun load() {}
        val joined = mutableListOf<Pair<String, String>>()
        override suspend fun join(buttonId: String, buttonName: String): SharedButton {
            joined += buttonId to buttonName
            return SharedButton(buttonId, -1, buttonName, "Tap", "Hello")
        }
        override suspend fun add(button: ButtonEntity) {
            calls++
            gate?.await()
            if (fail) error("Disk unavailable")
            buttons.value += button.toButton()
        }
    }

    private class FakeContacts : ContactRepository {
        val connected = mutableListOf<Contact>()
        override fun contacts() = MutableStateFlow(connected.toList())
        override suspend fun myContact() = Contact("public-id", "Guest")
        override suspend fun connect(person: Contact) {
            connected += person
        }
    }

    private class FakeSession : SessionRepository {
        private val signedIn = MutableStateFlow<String?>(null)
        override fun activeUserIds() = signedIn
        override suspend fun markRegistered(userId: String) {
            signedIn.value = userId
        }
    }
}
