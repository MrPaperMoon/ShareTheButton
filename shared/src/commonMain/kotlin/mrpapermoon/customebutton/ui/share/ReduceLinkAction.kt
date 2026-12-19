package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.InternalEvent

/** Both invitation screens show the same feedback for clipboard and system share actions. */
internal fun InternalEvent.linkFeedback(): InvitationEffect? {
    return when (this) {
        InvitationInternalEvent.LinkCopied -> InvitationEffect.OnCopyLink
        is InvitationInternalEvent.ActionFailed -> InvitationEffect.Failure(error)
        else -> null
    }
}
