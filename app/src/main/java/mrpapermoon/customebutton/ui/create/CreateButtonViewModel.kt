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

/** Owns one draft and the save attempt for the lifetime of the editor entry. */
@Inject
class CreateButtonViewModel(actor: CreateButtonActor) : ViewModel(), EventHandler {
    /** Current step and availability of editor controls. */
    val viewState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable text and color. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    /** Feedback to dismiss or a pending transition once the editor resumes. */
    val effect: StateFlow<CreateButtonEffect?>
        field = MutableStateFlow<CreateButtonEffect?>(null)

    private val reducer = CreateButtonEventReducer(
        viewState.asStateAccess(),
        draftState.asStateAccess(),
        effect.asStateAccess(),
        actor,
        viewModelScope,
    )

    override fun onEvent(event: Event) = reducer(event)
}
