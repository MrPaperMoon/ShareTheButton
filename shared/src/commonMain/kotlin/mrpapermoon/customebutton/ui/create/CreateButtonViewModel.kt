package mrpapermoon.customebutton.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEvent
import mrpapermoon.customebutton.ui.create.draft.DraftButtonEventReducer
import mrpapermoon.customebutton.ui.reduceEvent
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

@Inject
class CreateButtonViewModel(private val repository: ButtonRepository) : ViewModel(), EventHandler {
    /** Wizard navigation and save status, independent of edits to the draft. */
    val viewState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable fields observed only by draft-dependent widgets. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    private val wizardReducer = CreateButtonEventReducer()
    private val draftReducer = DraftButtonEventReducer()
    private val buttonId = Uuid.random().toString()

    override fun onEvent(event: Event) {
        val wizard = viewState.value
        when (event) {
            is DraftButtonEvent -> {
                if (!wizard.enabled) return
                draftReducer.reduceEvent(event, draftState)
                if (wizard.error == UiError.Input && draftState.value.dataIsValid) {
                    wizardReducer.reduceEvent(CreateButtonEvent.DismissError, viewState)
                }
            }
            CreateButtonEvent.Save -> {
                if (!wizard.enabled) return
                val draft = draftState.value
                if (!draft.dataIsValid) {
                    wizardReducer.reduceEvent(CreateButtonEvent.Failed(UiError.Input), viewState)
                    return
                }
                wizardReducer.reduceEvent(CreateButtonEvent.Save, viewState)
                viewModelScope.launch { save(draft) }
            }
            is CreateButtonEvent -> wizardReducer.reduceEvent(event, viewState)
        }
    }

    private suspend fun save(draft: ButtonUiState) {
        val result = runCatchingExceptions {
            repository.add(ButtonEntity(buttonId, draft.color, draft.title, draft.actionText, draft.notificationText))
            CreateButtonEvent.Saved(buttonId)
        }.getOrElse { error ->
            CreateButtonEvent.Failed(error.reportFailure("Saving button failed"))
        }
        onEvent(result)
    }
}
