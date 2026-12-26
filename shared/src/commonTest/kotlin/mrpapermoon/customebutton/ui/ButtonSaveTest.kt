package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import mrpapermoon.customebutton.ui.create.CreateButtonEffect
import mrpapermoon.customebutton.ui.create.CreateButtonEvent
import mrpapermoon.customebutton.ui.create.CreateButtonEventReducer
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent

@OptIn(ExperimentalCoroutinesApi::class)
class ButtonSaveTest {
    private val repository = FakeButtons()
    private val initialDraft = ButtonUiState(
        title = "Hug",
        actionText = "Send",
        notificationText = "Miss you!",
    )
    private val draft = TestState(initialDraft)
    private val state = TestState(CreateButtonViewState())
    private val effect = TestState<CreateButtonEffect?>(null)

    @Test
    fun savesOnceAndCompletesOnlyAfterSuccess() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            effect.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        val prefix = "A".repeat(22)
        reducer(DraftButtonEvent.TitleChanged("  $prefix  B "))
        reducer(DraftButtonEvent.ActionChanged(" \tSend  now\u00A0"))
        reducer(DraftButtonEvent.NotificationChanged(" Miss\t\n\u00A0you!\u0085"))
        reducer(CreateButtonEvent.Save)
        reducer(CreateButtonEvent.Save)
        reducer(DraftButtonEvent.TitleChanged("Too late"))
        runCurrent()

        assertEquals("$prefix B ", draft.value.title)
        assertNull(effect.value)
        val saved = repository.attempts.single()
        assertEquals("$prefix B", saved.title)
        assertEquals("Send now", saved.actionText)
        assertEquals("Miss you!", saved.notificationText)

        gate.complete(Unit)
        runCurrent()
        assertEquals(CreateButtonEffect.OpenInvitation(saved.copy(title = "Published")), effect.value)
        assertEquals(false, state.value.enabled)
        assertEquals(1, repository.attempts.size)
    }

    @Test
    fun failedSaveKeepsDraftAndRetriesWithTheSameId() = runTest {
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            effect.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        repository.fail = true
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(true, state.value.enabled)
        assertEquals(initialDraft, draft.value)
        assertIs<CreateButtonEffect.ShowError>(effect.value)
        val firstAttempt = repository.attempts.single()

        repository.fail = false
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(listOf(firstAttempt, firstAttempt), repository.attempts)
        assertEquals(CreateButtonEffect.OpenInvitation(firstAttempt.copy(title = "Published")), effect.value)
    }

    private class FakeButtons : ButtonRepository {
        val attempts = mutableListOf<SharedButton>()
        var fail = false
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun add(button: SharedButton): SharedButton {
            attempts += button
            gate?.await()
            if (fail) error("No response")
            return button.copy(title = "Published")
        }

        override val buttons = MutableStateFlow(emptyList<SharedButton>())
        override suspend fun get(id: String): SharedButton? = error("Unexpected read")
        override suspend fun load() = error("Unexpected load")
        override suspend fun join(buttonId: String, buttonName: String) = error("Unexpected join")
    }
}
