package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.DeliveryReport
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShareButtonTest {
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
    fun pressRequiresReadyButtonIgnoresDoubleTapAndAllowsRetryAfterFailure() = runTest(dispatcher) {
        val button = SharedButton("owner-id", 0xFF9DE0C3.toInt(), "Hug", "Send", "Hello")
        val repository = object : ButtonRepository {
            override val buttons = MutableStateFlow(emptyList<SharedButton>())
            override suspend fun get(id: String) = button.takeIf { it.id == id }
            override suspend fun load() = error("Unexpected load")
            override suspend fun add(button: SharedButton) = error("Unexpected save")
            override suspend fun join(buttonId: String, buttonName: String) = error("Unexpected join")
        }
        val calls = mutableListOf<String>()
        val firstRequest = CompletableDeferred<DeliveryReport>()
        val actor = ShareButtonActor(
            repository = repository,
            selection = ButtonSelection.Existing(button.id),
            invitation = InvitationActor(clipboard = {}, shareInvitation = {}),
            qrGenerator = { QrImage(1, 1, intArrayOf(0)) },
            pressButton = { id ->
                calls += id
                if (calls.size == 1) firstRequest.await() else DeliveryReport(1, 0)
            },
        )
        val vm = ButtonViewModel(CreateButtonActor(repository)) { selection ->
            assertEquals(ButtonSelection.Existing(button.id), selection)
            actor
        }
        store.put("button", vm)
        vm.selectButton(button.id)
        vm.openInvitation { error("The selected button should be available") }

        vm.onEvent(ShareButtonEvent.Press)
        runCurrent()
        val ready = vm.invitationState.value
        assertEquals(true, ready.canPress)
        assertEquals(emptyList<String>(), calls)

        vm.onEvent(ShareButtonEvent.Press)
        vm.onEvent(ShareButtonEvent.Press)
        runCurrent()
        assertEquals(ready.copy(isSending = true), vm.invitationState.value)
        assertEquals(listOf(button.id), calls)

        firstRequest.completeExceptionally(IllegalStateException("Unavailable"))
        runCurrent()
        assertEquals(UiError.State, (vm.invitationState.value.effect as InvitationEffect.Failure).error)
        vm.onEvent(InvitationEvent.MessageShown)
        runCurrent()
        assertEquals(ready, vm.invitationState.value)

        vm.onEvent(ShareButtonEvent.Press)
        runCurrent()
        assertEquals(ready, vm.invitationState.value)
        assertEquals(listOf(button.id, button.id), calls)
    }
}
