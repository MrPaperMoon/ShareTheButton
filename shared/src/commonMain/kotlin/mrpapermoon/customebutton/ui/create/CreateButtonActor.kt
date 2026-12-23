package mrpapermoon.customebutton.ui.create

import dev.zacsweers.metro.Inject
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

/**
 * Validates and saves drafts for one creation wizard. Each platform ViewModel needs its own
 * actor so retries reuse the same button ID and a new wizard gets a fresh ID.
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
        if (!draft.isValid) return CreateButtonEffect.ShowError(UiError.Input)

        val result = runCatchingExceptions {
            val button = ButtonEntity(
                id = buttonId,
                color = draft.color,
                title = draft.title,
                actionText = draft.actionText,
                notificationText = draft.notificationText,
                icon = draft.icon,
            )
            repository.add(button)
            CreateButtonInternalEvent.Saved(buttonId)
        }

        return result.getOrElse { error ->
            val uiError = error.reportFailure { "Saving button failed" }
            CreateButtonEffect.ShowError(uiError)
        }
    }
}
