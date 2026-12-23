package mrpapermoon.customebutton.ui.share

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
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
    private val sent = Channel<Unit>(Channel.CONFLATED)

    /**
     * One-shot confirmation for the sender. Only a nonempty, fully accepted report qualifies.
     * A pending confirmation survives a collector change, but a consumed one never replays.
     */
    val pressConfirmations = sent.receiveAsFlow()

    override fun reduce(event: Event) {
        when (event) {
            ShareButtonEvent.Press -> {
                val accepted = state.updateIf({ it.canPress }) { it.copy(isSending = true, effect = null) }
                if (accepted) act(event)
            }

            InvitationEvent.Started -> if (state().linkState == InvitationLinkState.Loading) act(event)
            InvitationEvent.Retry -> {
                val accepted = state.updateIf({ it.linkState == InvitationLinkState.Failed }) {
                    it.copy(linkState = InvitationLinkState.Loading, effect = null)
                }
                if (accepted) act(event)
            }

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

    private fun onPress(result: InternalEvent) {
        state.update { current ->
            when (result) {
                ShareButtonInternalEvent.PressSent,
                ShareButtonInternalEvent.PressFinished -> current.copy(isSending = false)
                is InvitationInternalEvent.ActionFailed -> current.copy(
                    isSending = false,
                    effect = InvitationEffect.Failure(result.error),
                )
                else -> current
            }
        }
        if (result == ShareButtonInternalEvent.PressSent) sent.trySend(Unit)
    }

    private fun onPrepared(result: InternalEvent) {
        state.update { current ->
            when (result) {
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
