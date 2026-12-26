package mrpapermoon.customebutton.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.util.asStateAccess

/**
 * Starts invitation preparation once per Android ViewModel so recomposition can reuse
 * the prepared link and QR code.
 *
 * Android provides clipboard access and the system share sheet. [ContactInviteEventReducer]
 * decides whether a tap still refers to the displayed invitation and handles the result.
 */
@Inject
class ContactInviteViewModel(actor: ContactInviteActor) : ViewModel(), EventHandler {
    /** Contact preview, link and QR code. */
    val viewState: StateFlow<ContactInviteState>
        field = MutableStateFlow(ContactInviteState())

    /** Feedback awaiting acknowledgement by the invitation screen. */
    val effect: StateFlow<InvitationEffect?>
        field = MutableStateFlow<InvitationEffect?>(null)

    private val reducer = ContactInviteEventReducer(
        viewState.asStateAccess(),
        effect.asStateAccess(),
        actor,
        viewModelScope,
    )

    init {
        onEvent(InvitationEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
