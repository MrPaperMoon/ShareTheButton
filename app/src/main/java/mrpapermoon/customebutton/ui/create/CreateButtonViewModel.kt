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

/** The form entry owns the draft and save attempt shared with its review screen. */
@Inject
class CreateButtonViewModel(actor: CreateButtonActor) : ViewModel(), EventHandler {
    /** Availability of editing, saving and returning from review. */
    val viewState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable text and color. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    /** Feedback to dismiss or a pending invitation once the review resumes. */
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
