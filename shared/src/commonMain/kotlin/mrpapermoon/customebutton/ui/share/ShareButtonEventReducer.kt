package mrpapermoon.customebutton.ui.share

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/** Enables sharing as soon as the link is ready, even while the QR code is being generated. */
class ShareButtonEventReducer(
    state: StateAccess<ShareButtonViewState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ShareButtonViewState>(state, actor, scope) {
    override fun reduce(event: Event) {
        when (event) {
            ShareButtonEvent.Press -> {
                val accepted = state.updateIf({ it.canPress }) { it.copy(isSending = true) }
                if (accepted) act(event)
            }

            InvitationEvent.Started -> prepare(event, InvitationLinkState.Initial)
            InvitationEvent.Retry -> prepare(event, InvitationLinkState.Failed)

            is InvitationEvent.LinkAction -> if (event.link == state().linkState.link) act(event)
            InvitationEvent.MessageShown -> state.update { it.copy(effect = null) }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (request) {
            ShareButtonEvent.Press -> onPress(result)
            InvitationEvent.Started, InvitationEvent.Retry -> onPrepared(result)
            is InvitationEvent.LinkAction -> {
                val feedback = result.linkFeedback() ?: return
                state.update { it.copy(effect = feedback) }
            }
        }
    }

    private fun prepare(event: Event, from: InvitationLinkState) {
        val accepted = state.updateIf({ it.linkState == from }) {
            it.copy(linkState = InvitationLinkState.Loading, effect = null)
        }
        if (accepted) act(event)
    }

    private fun onPress(result: InternalEvent) {
        state.update { current ->
            when (result) {
                ShareButtonInternalEvent.PressFinished -> current.copy(isSending = false)
                is InvitationInternalEvent.ActionFailed -> current.copy(effect = InvitationEffect.Failure(result.error))
                else -> current
            }
        }
    }

    private fun onPrepared(result: InternalEvent) {
        state.update { current ->
            when (result) {
                ShareButtonInternalEvent.MissingSelection -> current.copy(effect = InvitationEffect.Close)
                is ShareButtonInternalEvent.LinkPrepared -> current.copy(
                    button = result.button,
                    linkState = InvitationLinkState.Ready(result.link),
                )
                is ShareButtonInternalEvent.QrPrepared -> current.copy(qr = result.qr)
                is InvitationInternalEvent.PreparationFailed -> current.copy(
                    linkState = InvitationLinkState.Failed,
                    effect = InvitationEffect.Failure(result.error),
                )
                else -> current
            }
        }
    }
}
