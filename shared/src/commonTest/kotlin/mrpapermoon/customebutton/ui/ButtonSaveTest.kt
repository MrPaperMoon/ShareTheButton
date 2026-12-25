package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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

    @Test
    fun savesOnceAndCompletesOnlyAfterSuccess() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        reducer(CreateButtonEvent.Save)
        reducer(CreateButtonEvent.Save)
        reducer(DraftButtonEvent.TitleChanged("Too late"))
        runCurrent()

        assertEquals(initialDraft, draft.value)
        assertNull(state.value.createdButton)
        val saved = repository.attempts.single()
        assertEquals(initialDraft.title, saved.title)

        gate.complete(Unit)
        runCurrent()
        assertEquals(saved.copy(title = "Published"), state.value.createdButton)
        assertEquals(CreateButtonEffect.OpenInvitation, state.value.effect)
        assertEquals(1, repository.attempts.size)
    }

    @Test
    fun failedSaveKeepsDraftAndRetriesWithTheSameId() = runTest {
        val reducer = CreateButtonEventReducer(
            state.access,
            draft.access,
            CreateButtonActor(repository),
            backgroundScope,
        )
        repository.fail = true
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertNull(state.value.createdButton)
        assertEquals(initialDraft, draft.value)
        assertNotNull(state.value.error)
        val firstAttempt = repository.attempts.single()

        repository.fail = false
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(listOf(firstAttempt, firstAttempt), repository.attempts)
        assertEquals(firstAttempt.copy(title = "Published"), state.value.createdButton)
        assertNull(state.value.error)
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
