package mrpapermoon.customebutton.ui.create

import dev.zacsweers.metro.Inject
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

/**
 * Validates the reviewed text before saving. One actor belongs to one creation flow,
 * so a retry uses the same ID while a new form gets a fresh ID.
 */
@Inject
class CreateButtonActor(private val repository: ButtonRepository) : Actor {
    private val buttonId = Uuid.random().toString()

    override fun act(event: Event): Flow<InternalEvent> {
        return flow {
            if (event is SaveDraft) emit(save(event.draft))
        }
    }

    private suspend fun save(draft: ButtonUiState): CreateButtonInternalEvent {
        if (!draft.isValid) return CreateButtonInternalEvent.Failed(UiError.Input)

        val result = runCatchingExceptions {
            val button = SharedButton(
                id = buttonId,
                color = draft.color,
                title = draft.title,
                // The server still requires both fields for clients with a separate action label.
                actionText = draft.title,
                notificationText = draft.notificationText,
            )
            val saved = repository.add(button)
            CreateButtonInternalEvent.Saved(saved)
        }

        return result.getOrElse { error ->
            val uiError = error.reportFailure { "Saving button failed" }
            CreateButtonInternalEvent.Failed(uiError)
        }
    }
}
