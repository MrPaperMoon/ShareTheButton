package mrpapermoon.customebutton.ui.button

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import mrpapermoon.customebutton.ui.create.CreateButtonEventReducer
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.share.ShareButtonEvent
import mrpapermoon.customebutton.ui.share.ShareButtonEventReducer
import mrpapermoon.customebutton.ui.share.ShareButtonViewState
import mrpapermoon.customebutton.util.asStateAccess

/** One visit to the button graph owns the draft and the invitation for that same button. */
@Inject
class ButtonViewModel(
    createActor: CreateButtonActor,
    private val shareActorFactory: ShareButtonActor.Factory,
) : ViewModel(), EventHandler {
    /** Editor step and save result observed by the editor and navigation. */
    val creationState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable text and color retained throughout creation. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    /** Link, QR code and press status for the current button. */
    val invitationState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    private val editor = CreateButtonEventReducer(
        creationState.asStateAccess(),
        draftState.asStateAccess(),
        createActor,
        viewModelScope,
    )
    private var invitation: ShareButtonEventReducer? = null
    private var selectedButtonId: String? = null

    internal val buttonId: String?
        get() = creationState.value.createdButtonId ?: selectedButtonId

    internal fun selectButton(id: String) {
        selectedButtonId = id
    }

    /** Returns false if Android restored the route before the invitation could save its selection. */
    internal fun prepareInvitation(restoredId: String?): Boolean {
        if (invitation != null) return true
        val id = buttonId ?: restoredId ?: return false
        selectedButtonId = id
        invitation = ShareButtonEventReducer(
            invitationState.asStateAccess(),
            shareActorFactory.create(id),
            viewModelScope,
        )
        onEvent(InvitationEvent.Started)
        return true
    }

    override fun onEvent(event: Event) {
        if (event is ShareButtonEvent) invitation?.invoke(event) else editor(event)
    }
}
