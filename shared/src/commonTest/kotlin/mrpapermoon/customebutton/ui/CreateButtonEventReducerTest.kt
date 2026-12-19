package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.create.BUTTON_LIMIT
import mrpapermoon.customebutton.ui.create.CreateButtonEffect
import mrpapermoon.customebutton.ui.create.CreateButtonEvent
import mrpapermoon.customebutton.ui.create.CreateButtonEventReducer
import mrpapermoon.customebutton.ui.create.CreateButtonInternalEvent
import mrpapermoon.customebutton.ui.create.CreateButtonStep
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.create.SaveDraft
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent

@OptIn(ExperimentalCoroutinesApi::class)
class CreateButtonEventReducerTest {
    private val draft = TestState(ButtonUiState(title = "Title", actionText = "Tap", notificationText = "Hello"))
    private val wizard = TestState(CreateButtonViewState(step = CreateButtonStep.Confirm))
    private val actor = TestActor()

    private fun TestScope.screen(): (Event) -> Unit {
        val reducer = CreateButtonEventReducer(wizard.access, draft.access, actor, backgroundScope)
        return { event ->
            reducer(event)
            runCurrent()
        }
    }

    @Test
    fun draftAndStepEditsKeepTheOtherSnapshot() = runTest {
        val reduce = screen()
        val initial = CreateButtonViewState()
        wizard.value = initial
        reduce(CreateButtonEvent.Previous)
        assertSame(initial, wizard.value)
        reduce(DraftButtonEvent.TitleChanged("New button"))
        assertEquals("New_button", draft.value.title)
        assertSame(initial, wizard.value)
        val edited = draft.value
        reduce(CreateButtonEvent.Next)
        assertSame(edited, draft.value)
        assertEquals(CreateButtonStep.Color, wizard.value.step)
        reduce(CreateButtonEvent.Previous)
        assertEquals(initial, wizard.value)
        reduce(CreateButtonEvent.Next)
        reduce(CreateButtonEvent.Next)
        val last = wizard.value
        reduce(CreateButtonEvent.Next)
        assertSame(last, wizard.value)
        assertTrue(actor.requests.isEmpty())
    }

    @Test
    fun emptyDraftStopsAtTheReducerAndAnOversizedOneReachesTheActor() = runTest {
        val reduce = screen()
        reduce(DraftButtonEvent.TitleChanged(""))
        reduce(CreateButtonEvent.Save)
        assertFalse(wizard.value.isSaving)
        assertEquals(UiError.Input, wizard.value.error)
        assertTrue(actor.requests.isEmpty())
        reduce(DraftButtonEvent.TitleChanged("x".repeat(BUTTON_LIMIT + 1)))
        reduce(CreateButtonEvent.Save)
        assertTrue(wizard.value.isSaving)
        assertSame(draft.value, assertIs<SaveDraft>(actor.requests.single()).draft)

        actor.reply(CreateButtonEffect.ShowError(UiError.Input))
        runCurrent()
        assertTrue(wizard.value.enabled)
        assertEquals(UiError.Input, wizard.value.error)
        reduce(DraftButtonEvent.TitleChanged("x".repeat(BUTTON_LIMIT)))
        assertNull(wizard.value.error)
        reduce(CreateButtonEvent.Save)
        assertTrue(wizard.value.isSaving)
        assertEquals(2, actor.requests.size)
    }

    @Test
    fun onlyAnActiveSaveCanCompleteAndTheSavedWizardIsFinal() = runTest {
        val reduce = screen()
        reduce(CreateButtonEvent.Save)
        val busy = wizard.value
        assertTrue(busy.isSaving)
        reduce(CreateButtonEvent.Save)
        reduce(CreateButtonEvent.Previous)
        assertSame(busy, wizard.value)
        actor.reply(CreateButtonInternalEvent.Saved("id"))
        runCurrent()
        assertFalse(wizard.value.isSaving)
        assertEquals("id", wizard.value.createdButtonId)
        val saved = wizard.value
        actor.reply(CreateButtonEffect.ShowError(UiError.Server))
        runCurrent()
        reduce(CreateButtonEvent.Save)
        assertSame(saved, wizard.value)
        assertEquals(1, actor.requests.size)
    }

    @Test
    fun editsPreserveServerFailureAndRetrySavesTheEditedDraft() = runTest {
        val reduce = screen()
        reduce(CreateButtonEvent.Save)
        actor.reply(CreateButtonEffect.ShowError(UiError.Server))
        runCurrent()
        assertTrue(wizard.value.enabled)
        reduce(DraftButtonEvent.ActionChanged("Try again"))
        assertEquals(UiError.Server, wizard.value.error)
        reduce(CreateButtonEvent.Save)
        assertNull(wizard.value.error)
        assertTrue(wizard.value.isSaving)
        assertEquals("Try_again", assertIs<SaveDraft>(actor.requests.last()).draft.actionText)
    }

    @Test
    fun wizardOnlyReadsTheDraftWhenItCanAffectTheTransition() = runTest {
        var reads = 0
        val access = StateAccess(
            read = {
                reads++
                draft.value
            },
            updateIf = { _, _ -> error("Unexpected edit") },
        )
        val reducer = CreateButtonEventReducer(wizard.access, access, actor, backgroundScope)
        reducer(CreateButtonEvent.Previous)
        runCurrent()
        assertEquals(0, reads)
        reducer(CreateButtonEvent.Save)
        reducer(CreateButtonEvent.Save)
        runCurrent()
        assertEquals(1, reads)
    }
}
