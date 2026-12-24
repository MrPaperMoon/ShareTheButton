package mrpapermoon.customebutton.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/**
 * The creation graph owns one ViewModel for both form and review. Edits and save requests
 * share a queue, so the actor sees the edits accepted before confirmation.
 */
@Inject
class CreateButtonViewModel(actor: CreateButtonActor) : ViewModel(), EventHandler {
    /** Validation and save status. */
    val viewState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable fields retained when returning from review. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    private val reducer = CreateButtonEventReducer(
        viewState.asStateAccess(),
        draftState.asStateAccess(),
        actor,
        viewModelScope,
    )

    override fun onEvent(event: Event) = reducer(event)
}
