package mrpapermoon.customebutton.ui

import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.contacts.ContactListActor
import mrpapermoon.customebutton.ui.contacts.ContactListEvent
import mrpapermoon.customebutton.ui.contacts.ContactListState
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import mrpapermoon.customebutton.ui.create.CreateButtonEvent
import mrpapermoon.customebutton.ui.create.CreateButtonStep
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent
import mrpapermoon.customebutton.ui.home.HomeActor
import mrpapermoon.customebutton.ui.home.HomeViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelLifecycleTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun clearingViewModelCancelsRepositoryCollector() = runTest(dispatcher) {
        val repository = FakeButtons()
        val vm = HomeViewModel(HomeActor(repository))
        store.put("home", vm)
        runCurrent()
        assertEquals(1, repository.buttons.subscriptionCount.value)
        store.clear()
        runCurrent()
        assertEquals(0, repository.buttons.subscriptionCount.value)
    }

    @Test
    fun contactObserversAndElapsedTimeDoNotTriggerRequests() = runTest(dispatcher) {
        var calls = 0
        val vm = contactsViewModel {
            calls++
            emptyList()
        }
        val observer = backgroundScope.launch { vm.viewState.collect {} }
        runCurrent()
        assertEquals(0, calls)

        vm.onEvent(ContactListEvent.Started)
        advanceTimeBy(60_000)
        assertEquals(1, calls)
        observer.cancel()
        runCurrent()
        backgroundScope.launch { vm.viewState.collect {} }
        advanceTimeBy(60_000)
        assertEquals(1, calls)

        vm.onEvent(ContactListEvent.Started)
        runCurrent()
        assertEquals(2, calls)
    }

    @Test
    fun slowRefreshKeepsTheListAndIgnoresOverlappingGesturesAndResumes() = runTest(dispatcher) {
        val people = listOf(Contact("alice", "Alice"))
        val response = CompletableDeferred<List<Contact>>()
        var calls = 0
        val vm = contactsViewModel {
            if (++calls == 1) people else response.await()
        }
        vm.onEvent(ContactListEvent.Started)
        runCurrent()
        vm.onEvent(ContactListEvent.Refresh)
        vm.onEvent(ContactListEvent.Refresh)
        vm.onEvent(ContactListEvent.Started)
        runCurrent()
        assertEquals(2, calls)
        assertEquals(ContactListState.Ready(people, isRefreshing = true), vm.viewState.value)

        response.complete(emptyList())
        runCurrent()
        assertEquals(ContactListState.Ready(emptyList()), vm.viewState.value)
    }

    @Test
    fun failedRefreshWaitsForAnExplicitRequest() = runTest(dispatcher) {
        var calls = 0
        val vm = contactsViewModel {
            if (++calls == 2) error("Offline")
            emptyList()
        }
        vm.onEvent(ContactListEvent.Started)
        runCurrent()
        vm.onEvent(ContactListEvent.Refresh)
        advanceTimeBy(60_000)
        assertEquals(2, calls)
        assertEquals(ContactListState.Failed(UiError.State), vm.viewState.value)
        vm.onEvent(ContactListEvent.Retry)
        runCurrent()
        assertEquals(3, calls)
        assertEquals(ContactListState.Ready(emptyList()), vm.viewState.value)
    }

    private fun contactsViewModel(load: suspend () -> List<Contact>): ContactListViewModel {
        val repository = object : ContactRepository {
            override suspend fun contacts() = load()
            override suspend fun myContact(): Contact = error("Unused")
            override suspend fun connect(person: Contact) = error("Unused")
        }
        val vm = ContactListViewModel(ContactListActor(repository))
        store.put("contacts", vm)
        return vm
    }

    @Test
    fun creatorKeepsDraftAcrossStepsAndSavesOnConfirmation() = runTest(dispatcher) {
        val repository = FakeButtons()
        val vm = CreateButtonViewModel(CreateButtonActor(repository))
        store.put("create", vm)
        assertEquals(CreateButtonStep.Text, vm.viewState.value.step)
        vm.onEvent(CreateButtonEvent.Previous)
        vm.onEvent(DraftButtonEvent.ColorChanged(0xFF123456.toInt()))
        vm.onEvent(CreateButtonEvent.Next)
        runCurrent()
        assertEquals(CreateButtonStep.Color, vm.viewState.value.step)
        vm.onEvent(DraftButtonEvent.TitleChanged("Miss you"))
        vm.onEvent(DraftButtonEvent.ActionChanged("SOS"))
        vm.onEvent(DraftButtonEvent.NotificationChanged("Hello"))
        vm.onEvent(CreateButtonEvent.SelectStep(CreateButtonStep.Color))
        runCurrent()
        assertEquals("Miss_you", vm.draftState.value.title)
        assertEquals(0, repository.buttons.value.size)
        vm.onEvent(CreateButtonEvent.SelectStep(CreateButtonStep.Confirm))
        vm.onEvent(CreateButtonEvent.Save)
        vm.onEvent(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(1, repository.buttons.value.size)
        assertEquals(0xFF123456.toInt(), repository.buttons.value.single().color)
        assertEquals(false, vm.viewState.value.enabled)
        assertEquals(repository.buttons.value.single().id, vm.viewState.value.createdButtonId)
    }

    @Test
    fun clearingViewModelDiscardsQueuedAndSubsequentEvents() = runTest(dispatcher) {
        val vm = CreateButtonViewModel(CreateButtonActor(FakeButtons()))
        store.put("create", vm)
        runCurrent()
        vm.onEvent(CreateButtonEvent.Next)
        store.clear()
        vm.onEvent(DraftButtonEvent.TitleChanged("Closed"))
        runCurrent()
        assertEquals(CreateButtonStep.Text, vm.viewState.value.step)
        assertEquals("", vm.draftState.value.title)
    }

    @Test
    fun confirmingEmptyDraftDoesNotSave() = runTest(dispatcher) {
        val repository = FakeButtons()
        val vm = CreateButtonViewModel(CreateButtonActor(repository))
        store.put("create", vm)
        vm.onEvent(CreateButtonEvent.SelectStep(CreateButtonStep.Confirm))
        vm.onEvent(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(0, repository.buttons.value.size)
        assertEquals(true, vm.viewState.value.enabled)
        assertEquals(null, vm.viewState.value.createdButtonId)
    }

    private class FakeButtons : ButtonRepository {
        override val buttons = MutableStateFlow<List<SharedButton>>(emptyList())
        override suspend fun add(button: ButtonEntity) {
            buttons.value += button.toButton()
        }

        override suspend fun get(id: String): ButtonEntity? = buttons.value.find { it.id == id }?.toEntity()
        override suspend fun load() = Unit
        override suspend fun join(buttonId: String, buttonName: String): SharedButton = error("Not used")
    }
}
