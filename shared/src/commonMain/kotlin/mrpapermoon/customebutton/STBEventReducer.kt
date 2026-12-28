package mrpapermoon.customebutton

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.domain.InvitationLink
import mrpapermoon.customebutton.logging.logBreadcrumb
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess
import mrpapermoon.customebutton.ui.UiError

/**
 * An invitation can wait for sign-in while the session subscription continues.
 * A notification tap waits only for session restoration. A different or absent recipient
 * discards the tap, and acknowledging an older press cannot clear a newer one.
 */
class STBEventReducer(
    state: StateAccess<STBState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<STBState>(state, actor, scope) {
    private val intents = Channel<DeepLinkReceived>(Channel.CONFLATED)

    init {
        scope.launch {
            intents.receiveAsFlow().collectLatest { collectResults(it) }
        }.invokeOnCompletion { intents.cancel() }
    }

    override fun reduce(event: Event) {
        when (event) {
            STBEvent.Started -> act(event)
            is STBEvent.NotificationOpened -> {
                val press = ButtonPress.decode(event.payload) ?: return
                state.updateIf({ !it.restored || it.account?.contactId == press.recipientId }) {
                    it.copy(pendingPress = press)
                }
            }
            is STBEvent.NotificationHandled -> state.updateIf({ it.pendingPress?.id == event.pressId }) {
                it.copy(pendingPress = null)
            }
            is DeepLinkReceived -> {
                if (intents.trySend(event).isFailure) logBreadcrumb { "Invitation collection is closed" }
            }
            InvitationMessageShown -> state.update { it.copy(notice = null) }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        if (result !is STBInternalEvent) return
        state.update { current ->
            when (result) {
                is STBInternalEvent.SessionChanged -> current.copy(
                    restored = true,
                    account = result.account,
                    pendingPress = current.pendingPress?.takeIf { it.recipientId == result.account?.contactId },
                )
                is STBInternalEvent.SessionFailed -> {
                    val message = if (result.error == UiError.Server) {
                        InvitationMessage.ServerError
                    } else {
                        InvitationMessage.StateError
                    }
                    STBState(restored = true, notice = current.notice ?: InvitationNotice(message))
                }
                is STBInternalEvent.InvitationFinished -> {
                    val message = result.invitation.message(result.error)
                    current.copy(notice = InvitationNotice(message))
                }
            }
        }
    }

    private fun InvitationLink.message(error: UiError?): InvitationMessage = when (error) {
        UiError.Server -> InvitationMessage.ServerError
        UiError.State -> InvitationMessage.StateError
        UiError.Input -> when (this) {
            is InvitationLink.Connect, InvitationLink.Invalid.Contact -> InvitationMessage.InvalidContact
            is InvitationLink.Join, InvitationLink.Invalid.Button -> InvitationMessage.InvalidButton
        }
        null -> when (this) {
            is InvitationLink.Connect -> InvitationMessage.ContactAdded
            is InvitationLink.Join -> InvitationMessage.ButtonAdded
            InvitationLink.Invalid.Contact -> InvitationMessage.InvalidContact
            InvitationLink.Invalid.Button -> InvitationMessage.InvalidButton
        }
    }
}
