package mrpapermoon.customebutton

import mrpapermoon.customebutton.domain.InvitationLink
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError

internal sealed interface STBInternalEvent : InternalEvent {
    data class SessionChanged(val account: RegisteredAccount?) : STBInternalEvent
    data class SessionFailed(val error: UiError) : STBInternalEvent
    data class InvitationFinished(val invitation: InvitationLink, val error: UiError? = null) : STBInternalEvent
}
