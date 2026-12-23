package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.DeepLinkReceived
import mrpapermoon.customebutton.FakeAuth
import mrpapermoon.customebutton.InvitationMessage
import mrpapermoon.customebutton.InvitationMessageShown
import mrpapermoon.customebutton.STBActor
import mrpapermoon.customebutton.STBEvent
import mrpapermoon.customebutton.STBEventReducer
import mrpapermoon.customebutton.STBState
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.ui.contacts.ContactInviteActor
import mrpapermoon.customebutton.ui.contacts.ContactInviteEventReducer
import mrpapermoon.customebutton.ui.contacts.ContactInviteState
import mrpapermoon.customebutton.ui.contacts.ContactListActor
import mrpapermoon.customebutton.ui.contacts.ContactListEvent
import mrpapermoon.customebutton.ui.contacts.ContactListEventReducer
import mrpapermoon.customebutton.ui.contacts.ContactListState
import mrpapermoon.customebutton.ui.create.BUTTON_LIMIT
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import mrpapermoon.customebutton.ui.create.CreateButtonEffect
import mrpapermoon.customebutton.ui.create.CreateButtonEvent
import mrpapermoon.customebutton.ui.create.CreateButtonEventReducer
import mrpapermoon.customebutton.ui.create.CreateButtonStep
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.create.NOTIFICATION_LIMIT
import mrpapermoon.customebutton.ui.create.SaveDraft
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent
import mrpapermoon.customebutton.ui.home.HomeActor
import mrpapermoon.customebutton.ui.home.HomeEvent
import mrpapermoon.customebutton.ui.home.HomeEventReducer
import mrpapermoon.customebutton.ui.home.HomeViewState
import mrpapermoon.customebutton.ui.share.InvitationActor
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.share.ShareButtonEvent
import mrpapermoon.customebutton.ui.share.ShareButtonEventReducer
import mrpapermoon.customebutton.ui.share.ShareButtonViewState
import mrpapermoon.customebutton.ui.welcome.WelcomeActor
import mrpapermoon.customebutton.ui.welcome.WelcomeEnterMode
import mrpapermoon.customebutton.ui.welcome.WelcomeEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeEventReducer
import mrpapermoon.customebutton.ui.welcome.WelcomeViewState
import mrpapermoon.customebutton.usecase.SignInUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenActorsTest {
    private fun fill(reducer: CreateButtonEventReducer) {
        reducer(DraftButtonEvent.TitleChanged(" Miss you "))
        reducer(DraftButtonEvent.ActionChanged("SOS"))
        reducer(CreateButtonEvent.SelectStep(CreateButtonStep.Confirm))
        reducer(DraftButtonEvent.NotificationChanged("I miss you!"))
    }

    @Test
    fun draftEditsDoNotEmitWizardStateAndChangingStepsKeepsTheDraft() = runTest {
        val state = MutableStateFlow(CreateButtonViewState())
        val draft = TestState(ButtonUiState())
        val reducer = CreateButtonEventReducer(
            state.testAccess(),
            draft.access,
            CreateButtonActor(FakeButtons()),
            backgroundScope,
        )
        val initial = state.value
        val emissions = mutableListOf<CreateButtonViewState>()
        backgroundScope.launch { state.collect { emissions += it } }
        runCurrent()

        reducer(DraftButtonEvent.TitleChanged(" Miss you "))
        reducer(DraftButtonEvent.ActionChanged("SOS"))
        reducer(DraftButtonEvent.NotificationChanged("I miss you!"))
        reducer(DraftButtonEvent.ColorChanged(42))
        runCurrent()
        assertEquals(listOf(initial), emissions)
        val edited = validDraft().copy(color = 42)
        assertEquals(edited, draft.value)

        reducer(CreateButtonEvent.Next)
        runCurrent()
        assertEquals(listOf(initial, initial.copy(step = CreateButtonStep.Color)), emissions)
        assertEquals(edited, draft.value)
    }

    @Test
    fun savesOnceAndCompletesOnlyAfterSuccess() = runTest {
        val repository = FakeButtons()
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val state = TestState(CreateButtonViewState())
        val draft = TestState(ButtonUiState())
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        fill(reducer)
        reducer(DraftButtonEvent.IconChanged(ButtonIcon.Work))
        reducer(CreateButtonEvent.Save)
        reducer(CreateButtonEvent.Save)
        reducer(DraftButtonEvent.TitleChanged("Too late"))
        runCurrent()
        assertEquals(validDraft().copy(icon = ButtonIcon.Work), draft.value)
        assertFalse(state.value.enabled)
        assertNull(state.value.createdButtonId)
        assertEquals(1, repository.calls)
        gate.complete(Unit)
        runCurrent()
        assertNotNull(state.value.createdButtonId)
        assertEquals("_Miss_you_", repository.buttons.value.single().title)
        assertEquals(ButtonIcon.Work, repository.buttons.value.single().icon)
    }

    @Test
    fun validationBelongsToTheColdSaveFlow() = runTest {
        val repository = FakeButtons()
        val actor = CreateButtonActor(repository)
        val valid = validDraft().copy(
            title = "T".repeat(BUTTON_LIMIT),
            actionText = "A".repeat(BUTTON_LIMIT),
            notificationText = "N".repeat(NOTIFICATION_LIMIT),
        )
        val save = actor.act(SaveDraft(valid))
        val oversized = listOf(
            valid.copy(title = valid.title + "T"),
            valid.copy(actionText = valid.actionText + "A"),
            valid.copy(notificationText = valid.notificationText + "N"),
        )
        for (invalid in oversized) {
            val result = actor.act(SaveDraft(invalid)).single()
            assertEquals(CreateButtonEffect.ShowError(UiError.Input), result)
        }
        assertEquals(0, repository.calls)
        save.single()
        assertEquals(1, repository.calls)
    }

    @Test
    fun oversizedDraftCanBeCorrectedAndSavedAfterValidation() = runTest {
        val repository = FakeButtons()
        val state = TestState(CreateButtonViewState())
        val draft = TestState(ButtonUiState())
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        fill(reducer)
        reducer(DraftButtonEvent.TitleChanged("T".repeat(BUTTON_LIMIT + 1)))
        reducer(CreateButtonEvent.Save)
        runCurrent()

        assertEquals(UiError.Input, state.value.error)
        assertTrue(state.value.enabled)
        assertEquals(0, repository.calls)

        reducer(DraftButtonEvent.TitleChanged("Fixed"))
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertNull(state.value.error)
        assertEquals("Fixed", repository.buttons.value.single().title)
    }

    @Test
    fun failedSaveKeepsDraftForRetry() = runTest {
        val repository = FakeButtons().apply { fail = true }
        val state = TestState(CreateButtonViewState())
        val draft = TestState(ButtonUiState())
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        fill(reducer)
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertNull(state.value.createdButtonId)
        assertEquals(validDraft(), draft.value)
        assertNotNull(state.value.error)
        repository.fail = false
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(1, repository.buttons.value.size)
        assertNull(state.value.error)
    }

    @Test
    fun invalidDraftDoesNotSaveAndNewCreatorStartsEmpty() = runTest {
        val repository = FakeButtons()
        val state = TestState(CreateButtonViewState())
        val draft = TestState(ButtonUiState())
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        fill(reducer)
        reducer(DraftButtonEvent.TitleChanged(""))
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(0, repository.calls)
        assertEquals(UiError.Input, state.value.error)
        reducer(DraftButtonEvent.TitleChanged("Fixed"))
        runCurrent()
        assertNull(state.value.error)
        val freshDraft = TestState(ButtonUiState())
        CreateButtonEventReducer(
            TestState(CreateButtonViewState()).access, freshDraft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        assertEquals("", freshDraft.value.title)
    }

    @Test
    fun guestEntryIsPersistedAndUpdatesState() = runTest {
        val session = FakeSession()
        val state = TestState(WelcomeViewState())
        val reducer = WelcomeEventReducer(
            state.access,
            WelcomeActor(SignInUseCase(FakeAuth(), FakeContacts(), session)),
            backgroundScope,
        )
        runCurrent()
        reducer(WelcomeEvent.SignIn(WelcomeEnterMode.GUEST))
        runCurrent()
        assertEquals(RegisteredAccount("guest", "public-id"), session.activeAccounts().value)
        assertTrue(state.value.entered)
    }

    @Test
    fun guestRegistrationFailureShowsServerMessageAndAllowsRetry() = runTest {
        var gate = CompletableDeferred<Unit>()
        val contacts = object : ContactRepository by FakeContacts() {
            override suspend fun myContact(): Contact {
                gate.await()
                throw RemoteDataException("Profile unavailable")
            }
        }
        val state = TestState(WelcomeViewState())
        val reducer = WelcomeEventReducer(
            state.access,
            WelcomeActor(SignInUseCase(FakeAuth(), contacts, FakeSession())),
            backgroundScope,
        )
        val enter = WelcomeEvent.SignIn(WelcomeEnterMode.GUEST)
        repeat(2) {
            reducer(enter)
            runCurrent()
            assertNull(state.value.error)
            assertTrue(state.value.progress)
            gate.complete(Unit)
            runCurrent()
            assertEquals(UiError.Server, state.value.error)
            assertFalse(state.value.progress)
            assertFalse(state.value.entered)
            gate = CompletableDeferred()
        }
    }

    @Test
    fun startupFailureReleasesSplashAndReportsStateError() = runTest {
        var attempts = 0
        val session = object : SessionRepository by FakeSession() {
            override fun activeAccounts() = flow {
                if (++attempts == 1) error("Unavailable")
                emit(RegisteredAccount("guest"))
            }
        }
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(session, FakeButtons(), FakeContacts()),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        runCurrent()
        assertEquals(false, state.value.isLoggedIn)
        assertEquals(InvitationMessage.StateError, state.value.notice?.message)
        reducer(InvitationMessageShown)
        runCurrent()
        assertNull(state.value.notice)
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(true, state.value.isLoggedIn)
    }

    @Test
    fun homeReflectsRepository() = runTest {
        val repository = FakeButtons()
        val state = TestState(HomeViewState())
        val home = HomeEventReducer(
            state.access, TestState<UiError?>(null).access,
            HomeActor(repository),
            backgroundScope,
        )
        home(HomeEvent.Started)
        runCurrent()
        val button = SharedButton("id", 0xFF9DE0C3.toInt(), "Title", "Action", "Notice")
        repository.buttons.value = listOf(button)
        runCurrent()
        assertEquals(listOf(button), state.value.buttons)
    }

    @Test
    fun startupWaitsForSessionAndSelectsReturningUser() = runTest {
        val gate = CompletableDeferred<Boolean>()
        val session = object : SessionRepository {
            override fun activeAccounts() = flow { emit(if (gate.await()) RegisteredAccount("guest") else null) }
            override suspend fun markRegistered(userId: String, contactId: String) = Unit
        }
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(session, FakeButtons(), FakeContacts()),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        runCurrent()
        assertNull(state.value.isLoggedIn)
        gate.complete(true)
        runCurrent()
        assertEquals(true, state.value.isLoggedIn)
    }

    @Test
    fun newSessionStartsAtWelcome() = runTest {
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(FakeSession(), FakeButtons(), FakeContacts()),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        runCurrent()
        assertEquals(false, state.value.isLoggedIn)
    }

    @Test
    fun welcomeDoesNotReadSession() = runTest {
        val session = object : SessionRepository {
            override fun activeAccounts() = error("Welcome must not read session")
            override suspend fun markRegistered(userId: String, contactId: String) = Unit
        }
        val state = TestState(WelcomeViewState())
        val reducer = WelcomeEventReducer(
            state.access,
            WelcomeActor(SignInUseCase(FakeAuth(), FakeContacts(), session)),
            backgroundScope,
        )
        runCurrent()
        assertFalse(state.value.entered)
        reducer(WelcomeEvent.SignIn(WelcomeEnterMode.GUEST))
        runCurrent()
        assertTrue(state.value.entered)
    }

    @Test
    fun cancellingScopeStopsSessionObservation() = runTest {
        var cancelled = false
        val session = object : SessionRepository {
            override fun activeAccounts() = flow<RegisteredAccount?> {
                try {
                    awaitCancellation()
                } finally {
                    cancelled = true
                }
            }

            override suspend fun markRegistered(userId: String, contactId: String) = Unit
        }
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(session, FakeButtons(), FakeContacts()),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        runCurrent()
        backgroundScope.cancel()
        runCurrent()
        assertTrue(cancelled)
        assertNull(state.value.isLoggedIn)
    }

    @Test
    fun incomingInvitationWaitsForLoginAndIsHandledOnce() = runTest {
        val session = FakeSession()
        val contacts = FakeContacts()
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(session, FakeButtons(), contacts),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        val peer = Contact("uid", "Alice")
        reducer(DeepLinkReceived("customebutton://connect/uid?name=Alice"))
        reducer(DeepLinkReceived("customebutton://connect/uid?name=%41lice"))
        runCurrent()
        assertTrue(contacts.connected.isEmpty())
        session.markRegistered("guest", "public-id")
        runCurrent()
        assertEquals(listOf(peer), contacts.connected)
        assertEquals(InvitationMessage.ContactAdded, state.value.notice?.message)
        reducer(InvitationMessageShown)
        runCurrent()
        assertNull(state.value.notice?.message)
    }

    @Test
    fun latestIntentReplacesAnInvitationAlreadyWaitingForLogin() = runTest {
        val session = FakeSession()
        val contacts = FakeContacts()
        val state = TestState(STBState())
        val reducer = STBEventReducer(state.access, STBActor(session, FakeButtons(), contacts), backgroundScope)
        reducer(STBEvent.Started)
        reducer(DeepLinkReceived("customebutton://connect/first?name=Alice"))
        runCurrent()
        assertEquals(false, state.value.isLoggedIn)
        assertEquals(2, session.activeAccounts().subscriptionCount.value)

        reducer(DeepLinkReceived("customebutton://connect/second?name=Bob"))
        runCurrent()
        assertTrue(contacts.connected.isEmpty())
        assertEquals(2, session.activeAccounts().subscriptionCount.value)
        session.markRegistered("guest", "public-id")
        runCurrent()

        assertEquals(listOf(Contact("second", "Bob")), contacts.connected)
        assertEquals(InvitationMessage.ContactAdded, state.value.notice?.message)
        assertEquals(true, state.value.isLoggedIn)
        assertEquals(1, session.activeAccounts().subscriptionCount.value)
        reducer(InvitationMessageShown)
        runCurrent()
        assertNull(state.value.notice)
        assertEquals(1, contacts.connected.size)
    }

    @Test
    fun aJoinIntentCancelsAnInFlightContactRequest() = runTest {
        val session = FakeSession().apply { markRegistered("guest", "public-id") }
        val buttons = FakeButtons()
        var connecting: Contact? = null
        val contacts = object : ContactRepository by FakeContacts() {
            override suspend fun connect(person: Contact) {
                connecting = person
                try {
                    awaitCancellation()
                } finally {
                    connecting = null
                }
            }
        }
        val state = TestState(STBState())
        val reducer = STBEventReducer(state.access, STBActor(session, buttons, contacts), backgroundScope)
        reducer(STBEvent.Started)
        reducer(DeepLinkReceived("customebutton://connect/first?name=Alice"))
        runCurrent()
        assertEquals(Contact("first", "Alice"), connecting)
        assertNull(state.value.notice)

        val id = "123e4567-e89b-42d3-a456-426614174000"
        reducer(DeepLinkReceived("customebutton://join/$id?name=Hello"))
        runCurrent()

        assertNull(connecting)
        assertEquals(listOf(id to "Hello"), buttons.joined)
        assertEquals(InvitationMessage.ButtonAdded, state.value.notice?.message)
        assertEquals(1, session.activeAccounts().subscriptionCount.value)
    }

    @Test
    fun aNewInvitationDoesNotWaitForThePreviousSnackbar() = runTest {
        val session = FakeSession().apply { markRegistered("guest", "public-id") }
        val contacts = FakeContacts()
        val state = TestState(STBState())
        val reducer = STBEventReducer(state.access, STBActor(session, FakeButtons(), contacts), backgroundScope)
        reducer(STBEvent.Started)
        reducer(DeepLinkReceived("customebutton://connect/first?name=Alice"))
        runCurrent()
        val first = assertNotNull(state.value.notice)
        reducer(DeepLinkReceived("customebutton://connect/second?name=Bob"))
        runCurrent()
        assertEquals(listOf(Contact("first", "Alice"), Contact("second", "Bob")), contacts.connected)
        val second = assertNotNull(state.value.notice)
        assertEquals(first.message, second.message)
        assertTrue(first !== second)
    }

    @Test
    fun joinUsesDecodedNameAndButtonId() = runTest {
        val session = FakeSession().apply { markRegistered("guest", "public-id") }
        val buttons = FakeButtons()
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(session, buttons, FakeContacts()),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        val id = "123e4567-e89b-42d3-a456-426614174000"
        reducer(DeepLinkReceived("customebutton://join/$id?name=A%20%26%20B"))
        runCurrent()
        assertEquals(listOf(id to "A & B"), buttons.joined)
        assertEquals(InvitationMessage.ButtonAdded, state.value.notice?.message)
    }

    @Test
    fun invalidInvitationsShowFeedbackWithoutLoginAndUnrelatedLinksAreIgnored() = runTest {
        val contacts = FakeContacts()
        val buttons = FakeButtons()
        val state = TestState(STBState())
        val reducer = STBEventReducer(
            state.access,
            STBActor(FakeSession(), buttons, contacts),
            backgroundScope,
        )
        reducer(STBEvent.Started)
        runCurrent()
        val initial = state.value
        reducer(DeepLinkReceived("https://connect/uid?name=Alice"))
        runCurrent()
        assertEquals(initial, state.value)
        reducer(DeepLinkReceived("customebutton://join/bad-id?name=Alice"))
        runCurrent()
        assertEquals(InvitationMessage.InvalidButton, state.value.notice?.message)
        reducer(InvitationMessageShown)
        reducer(DeepLinkReceived("customebutton://connect/uid?name=A&name=B"))
        runCurrent()
        assertEquals(InvitationMessage.InvalidContact, state.value.notice?.message)
        assertTrue(contacts.connected.isEmpty())
        assertTrue(buttons.joined.isEmpty())
    }

    @Test
    fun invitationActorsCopyAndShareOnlyTheirOwnReadyLink() = runTest {
        val copied = mutableListOf<String>()
        val shared = mutableListOf<String>()
        val qr = QrImage(1, 1, intArrayOf(0))
        val qrReady = CompletableDeferred<QrImage>()
        val contactState = TestState(ContactInviteState())
        val shareState = TestState(ShareButtonViewState())
        val linkActions = InvitationActor(clipboard = { copied += it }, shareInvitation = { shared += it })
        val contact = ContactInviteEventReducer(
            contactState.access,
            ContactInviteActor(FakeContacts(), { qrReady.await() }, linkActions),
            backgroundScope,
        )
        contact(InvitationEvent.Started)
        val buttons = FakeButtons()
        val button = SharedButton("123e4567-e89b-12d3-a456-426614174000", -1, "Hello", "Tap", "Hi")
        buttons.buttons.value = listOf(button)
        val shareActor = ShareButtonActor(
            repository = buttons,
            buttonId = button.id,
            invitation = linkActions,
            qrGenerator = { qrReady.await() },
            pressButton = { error("Unexpected press") },
        )
        val invitation = ShareButtonEventReducer(shareState.access, shareActor, backgroundScope)
        invitation(InvitationEvent.Started)
        val links = listOf(
            "customebutton://connect/public-id?name=Guest",
            "customebutton://join/${button.id}?name=Hello",
        )
        contact(InvitationEvent.OnCopyClick(links.first()))
        invitation(InvitationEvent.OnShareClick(links.last()))
        runCurrent()
        assertTrue(copied.isEmpty())
        assertTrue(shared.isEmpty())
        assertEquals(links.first(), contactState.value.linkState.link)
        assertNull(contactState.value.qr)
        assertEquals(links.last(), shareState.value.linkState.link)
        assertNull(shareState.value.qr)

        contact(ShareButtonEvent.Press)
        for ((reducer, link) in listOf(contact, invitation).zip(links)) {
            reducer(InvitationEvent.OnCopyClick("stale"))
            reducer(InvitationEvent.OnShareClick("stale"))
            reducer(InvitationEvent.OnCopyClick(link))
            reducer(InvitationEvent.OnShareClick(link))
            runCurrent()
        }
        assertEquals(links, copied)
        assertEquals(links, shared)
        assertEquals(InvitationEffect.OnCopyLink, contactState.value.effect)
        assertEquals(InvitationEffect.OnCopyLink, shareState.value.effect)

        qrReady.complete(qr)
        runCurrent()
        assertEquals(qr, contactState.value.qr)
        assertEquals(InvitationEffect.OnCopyLink, contactState.value.effect)
        assertEquals(qr, shareState.value.qr)
        assertEquals(InvitationEffect.OnCopyLink, shareState.value.effect)
    }

    @Test
    fun contactListRetriesOnlyAfterFailure() = runTest {
        var attempts = 0
        val people = listOf(Contact("first", "Alice"))
        val repository = object : ContactRepository by FakeContacts() {
            override suspend fun contacts(): List<Contact> {
                if (++attempts == 1) error("Offline")
                return people
            }
        }
        val state = TestState<ContactListState>(ContactListState.Initial)
        val reducer = ContactListEventReducer(state.access, ContactListActor(repository), backgroundScope)
        reducer(ContactListEvent.Started)
        runCurrent()
        assertEquals(ContactListState.Failed(UiError.State), state.value)
        reducer(ContactListEvent.Retry)
        runCurrent()
        assertEquals(ContactListState.Ready(people), state.value)
        reducer(ContactListEvent.Retry)
        runCurrent()
        assertEquals(2, attempts)
    }

    @Test
    fun guestEntryIgnoresDoubleTapAndCanRetryAfterFailure() = runTest {
        var attempts = 0
        val gate = CompletableDeferred<Unit>()
        val session = object : SessionRepository {
            override fun activeAccounts() = MutableStateFlow<RegisteredAccount?>(null)
            override suspend fun markRegistered(userId: String, contactId: String) {
                if (++attempts == 1) {
                    gate.await()
                    error("Offline")
                }
            }
        }
        val state = TestState(WelcomeViewState())
        val reducer = WelcomeEventReducer(
            state.access,
            WelcomeActor(SignInUseCase(FakeAuth(), FakeContacts(), session)),
            backgroundScope,
        )
        val enter = WelcomeEvent.SignIn(WelcomeEnterMode.GUEST)
        reducer(enter)
        reducer(enter)
        runCurrent()
        assertTrue(state.value.progress)
        assertEquals(1, attempts)
        gate.complete(Unit)
        runCurrent()
        assertFalse(state.value.progress)
        assertFalse(state.value.entered)
        assertEquals(UiError.State, state.value.error)
        reducer(WelcomeEvent.ErrorShown)
        runCurrent()
        assertNull(state.value.error)
        reducer(enter)
        runCurrent()
        assertTrue(state.value.entered)
        assertEquals(2, attempts)
    }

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
        override suspend fun contacts() = connected.toList()
        override suspend fun myContact() = Contact("public-id", "Guest")
        override suspend fun connect(person: Contact) {
            connected += person
        }
    }

    private class FakeSession : SessionRepository {
        private val signedIn = MutableStateFlow<RegisteredAccount?>(null)
        override fun activeAccounts() = signedIn
        override suspend fun markRegistered(userId: String, contactId: String) {
            signedIn.value = RegisteredAccount(userId, contactId)
        }
    }
}
