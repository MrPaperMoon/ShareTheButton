package mrpapermoon.customebutton.ui.contacts

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess
import mrpapermoon.customebutton.ui.share.ContactInviteInternalEvent
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.InvitationInternalEvent
import mrpapermoon.customebutton.ui.share.InvitationLinkState
import mrpapermoon.customebutton.ui.share.linkFeedback

/** Keeps the link usable while the QR code is being generated. Rejects clicks on stale links. */
class ContactInviteEventReducer(
    state: StateAccess<ContactInviteState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ContactInviteState>(state, actor, scope) {
    override fun reduce(event: Event) {
        when (event) {
            InvitationEvent.Started -> if (state().linkState == InvitationLinkState.Loading) act(event)
            InvitationEvent.Retry -> {
                val accepted = state.updateIf({ it.linkState == InvitationLinkState.Failed }) {
                    ContactInviteState()
                }
                if (accepted) act(event)
            }

            is InvitationEvent.LinkAction -> if (event.link == state().linkState.link) act(event)
            InvitationEvent.MessageShown -> state.update { it.copy(effect = null) }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (request) {
            InvitationEvent.Started, InvitationEvent.Retry -> onPrepared(result)
            is InvitationEvent.LinkAction -> {
                val feedback = result.linkFeedback() ?: return
                state.update { it.copy(effect = feedback) }
            }
        }
    }

    private fun onPrepared(result: InternalEvent) {
        state.update { current ->
            when (result) {
                is ContactInviteInternalEvent.Prepared -> {
                    current.copy(
                        person = result.person,
                        linkState = InvitationLinkState.Ready(result.link),
                        qr = result.qr,
                    )
                }

                is InvitationInternalEvent.PreparationFailed -> {
                    current.copy(
                        linkState = InvitationLinkState.Failed,
                        effect = InvitationEffect.Failure(result.error),
                    )
                }

                else -> current
            }
        }
    }
}
