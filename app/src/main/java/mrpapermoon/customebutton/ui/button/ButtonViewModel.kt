package mrpapermoon.customebutton.ui.button

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import mrpapermoon.customebutton.ui.create.CreateButtonEventReducer
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.share.ButtonSelection
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.share.ShareButtonEvent
import mrpapermoon.customebutton.ui.share.ShareButtonEventReducer
import mrpapermoon.customebutton.ui.share.ShareButtonViewState
import mrpapermoon.customebutton.util.asStateAccess

/** One visit to the button graph owns the draft and the invitation for that same button. */
@AssistedInject
class ButtonViewModel(
    createActor: CreateButtonActor,
    @Assisted private val selected: ButtonSelection.Existing?,
    shareActorFactory: ShareButtonActor.Factory,
) : ViewModel(), EventHandler {
    /** Editor step and the published button available after a successful save. */
    val creationState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable text and color retained throughout creation. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    /** Link, QR code and press status for the current button. */
    val invitationState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    internal val selectedButtonId: String?
        get() = selection?.id

    private val editor = CreateButtonEventReducer(
        creationState.asStateAccess(),
        draftState.asStateAccess(),
        createActor,
        viewModelScope,
    )
    private val invitation by lazy {
        ShareButtonEventReducer(
            invitationState.asStateAccess(),
            shareActorFactory.create(selection),
            viewModelScope,
        )
    }

    private val selection: ButtonSelection?
        get() = creationState.value.createdButton?.let(ButtonSelection::Created) ?: selected

    override fun onEvent(event: Event) {
        if (event is ShareButtonEvent) invitation(event) else editor(event)
    }

    /** A direct entry supplies the selected button. A new editor starts without a selection. */
    @AssistedFactory
    fun interface Factory {
        fun create(selected: ButtonSelection.Existing?): ButtonViewModel
    }
}
