package mrpapermoon.customebutton.ui.share

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/**
 * Enables sharing as soon as the link is ready. A loaded button stays available even if QR generation fails.
 * Each press blocks further presses until its result restores the button and supplies any feedback.
 */
class ShareButtonEventReducer(
    state: StateAccess<ShareButtonViewState>,
    private val effect: StateAccess<InvitationEffect?>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ShareButtonViewState>(state, actor, scope) {
    override fun reduce(event: Event) {
        when (event) {
            ShareButtonEvent.Press -> {
                val accepted = state.updateIf({ it.canPress }) { it.copy(isSending = true) }
                if (!accepted) return

                effect.update { null }
                act(event)
            }

            InvitationEvent.Started -> prepare(event, InvitationLinkState.Initial)
            InvitationEvent.Retry -> prepare(event, InvitationLinkState.Failed)

            is InvitationEvent.LinkAction -> if (event.link == state().linkState.link) act(event)
            InvitationEvent.MessageShown -> effect.update { null }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (request) {
            ShareButtonEvent.Press -> onPress(result)
            InvitationEvent.Started, InvitationEvent.Retry -> onPrepared(result)
            is InvitationEvent.LinkAction -> {
                val feedback = result.linkFeedback() ?: return
                effect.update { feedback }
            }
        }
    }

    private fun prepare(event: Event, from: InvitationLinkState) {
        val accepted = state.updateIf({ it.linkState == from }) {
            it.copy(linkState = InvitationLinkState.Loading)
        }
        if (!accepted) return

        effect.update { null }
        act(event)
    }

    private fun onPress(result: InternalEvent) {
        val feedback = when (result) {
            ShareButtonInternalEvent.PressSent -> InvitationEffect.PressSent()
            ShareButtonInternalEvent.PressFinished -> null
            is InvitationInternalEvent.ActionFailed -> InvitationEffect.Failure(result.error)
            else -> return
        }
        state.update { it.copy(isSending = false) }
        if (feedback != null) effect.update { feedback }
    }

    private fun onPrepared(result: InternalEvent) {
        when (result) {
            ShareButtonInternalEvent.MissingSelection -> effect.update { InvitationEffect.Close }
            is ShareButtonInternalEvent.LinkPrepared -> state.update {
                it.copy(button = result.button, linkState = InvitationLinkState.Ready(result.link))
            }
            is ShareButtonInternalEvent.QrPrepared -> state.update { it.copy(qr = result.qr) }
            is InvitationInternalEvent.PreparationFailed -> {
                state.update { it.copy(linkState = InvitationLinkState.Failed) }
                // A failed load already has an inline retry. A QR error leaves the button usable.
                if (!state().button.isStub) effect.update { InvitationEffect.Failure(result.error) }
            }
        }
    }
}
