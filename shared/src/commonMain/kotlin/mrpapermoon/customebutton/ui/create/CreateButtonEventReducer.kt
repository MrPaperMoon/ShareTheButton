package mrpapermoon.customebutton.ui.create

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEventReducer

/**
 * Keeps editor state, the draft and pending effects independently observable.
 * A missing field can be reported immediately. [CreateButtonActor] decides whether
 * the completed draft is valid and may be persisted.
 */
class CreateButtonEventReducer(
    state: StateAccess<CreateButtonViewState>,
    private val draft: StateAccess<ButtonUiState>,
    private val effect: StateAccess<CreateButtonEffect?>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<CreateButtonViewState>(state, actor, scope) {
    private val draftReducer = DraftButtonEventReducer(draft)

    override fun reduce(event: Event) {
        if (!state().enabled) return

        when (event) {
            is DraftButtonEvent -> edit(event)
            CreateButtonEvent.Save -> submit()
            is CreateButtonEvent.SelectStep -> state.updateIf({ it.enabled }) { it.copy(step = event.step) }
            CreateButtonEvent.Next -> state.updateIf({ it.enabled && it.canGoNext }) {
                it.copy(step = CreateButtonStep.entries[it.step.ordinal + 1])
            }
            CreateButtonEvent.Previous -> state.updateIf({ it.enabled && it.canGoBack }) {
                it.copy(step = CreateButtonStep.entries[it.step.ordinal - 1])
            }
            CreateButtonEvent.DismissError -> effect.update { null }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (result) {
            is CreateButtonInternalEvent.Saved -> {
                effect.update { CreateButtonEffect.OpenInvitation(result.button) }
            }
            is CreateButtonInternalEvent.Failed -> {
                state.update { it.copy(enabled = true) }
                effect.update { CreateButtonEffect.ShowError(result.error) }
            }
        }
    }

    private fun edit(event: DraftButtonEvent) {
        draftReducer.reduce(event)
        val error = (effect() as? CreateButtonEffect.ShowError)?.error
        if (error == UiError.Input && !draft().hasEmptyFields) {
            effect.update { null }
        }
    }

    private fun submit() {
        val snapshot = draft().forReview()
        if (snapshot.hasEmptyFields) {
            effect.update { CreateButtonEffect.ShowError(UiError.Input) }
            return
        }

        val accepted = state.updateIf({ it.enabled }) { it.copy(enabled = false) }
        if (!accepted) return

        effect.update { null }
        act(SaveDraft(snapshot))
    }
}
