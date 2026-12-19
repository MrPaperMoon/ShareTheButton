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
 * Exposes the wizard and its draft as independently observable Android state.
 *
 * Compose can observe field edits through [draftState] without publishing a new wizard
 * snapshot for each keystroke. Both states share one queue so a save sees the
 * edits queued before it. [CreateButtonActor] validates the snapshot before saving.
 */
@Inject
class CreateButtonViewModel(actor: CreateButtonActor) : ViewModel(), EventHandler {
    /** Wizard navigation, validation and save status. */
    val viewState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable fields retained across wizard steps. */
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
