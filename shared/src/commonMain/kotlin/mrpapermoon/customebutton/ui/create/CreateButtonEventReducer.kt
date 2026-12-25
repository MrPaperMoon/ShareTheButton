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
 * Coordinates the two independently observed snapshots owned by the native ViewModel.
 * A missing field can be reported immediately. [CreateButtonActor] decides whether
 * the completed draft is valid and may be persisted.
 */
class CreateButtonEventReducer(
    state: StateAccess<CreateButtonViewState>,
    private val draft: StateAccess<ButtonUiState>,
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
            CreateButtonEvent.DismissError -> state.update { it.copy(effect = null) }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        state.updateIf({ it.isSaving }) { current ->
            when (result) {
                is CreateButtonInternalEvent.Saved -> current.copy(
                    createdButton = result.button,
                    effect = CreateButtonEffect.OpenInvitation,
                )
                is CreateButtonInternalEvent.Failed -> current.copy(
                    enabled = true,
                    effect = CreateButtonEffect.ShowError(result.error),
                )
                else -> current
            }
        }
    }

    private fun edit(event: DraftButtonEvent) {
        draftReducer.reduce(event)
        if (state().error == UiError.Input && !draft().hasEmptyFields) {
            state.updateIf({ it.error == UiError.Input }) { it.copy(effect = null) }
        }
    }

    private fun submit() {
        val snapshot = draft()
        if (snapshot.hasEmptyFields) {
            state.updateIf({ it.enabled }) { it.copy(effect = CreateButtonEffect.ShowError(UiError.Input)) }
            return
        }

        val accepted = state.updateIf({ it.enabled && it.createdButton == null }) {
            it.copy(enabled = false, effect = null)
        }
        if (accepted) act(SaveDraft(snapshot))
    }
}
