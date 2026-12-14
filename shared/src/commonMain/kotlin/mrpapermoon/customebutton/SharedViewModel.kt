package mrpapermoon.customebutton

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.domain.InvitationLink
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

/** @property link Untrusted URI delivered by the platform. */
class DeepLinkReceived(val link: String) : Event

enum class InvitationMessage {
    ContactAdded, InvalidContact, ButtonAdded, InvalidButton, ServerError, StateError
}

/** @property message Feedback for one distinct delivery, even for identical outcomes. */
class InvitationNotice internal constructor(val message: InvitationMessage)

data object InvitationMessageShown : Event

/**
 * @property isLoggedIn Null until the stored session is checked.
 * @property pending Invitations waiting for a session or an earlier delivery.
 * @property accepting Whether the first invitation is being processed.
 * @property notice Feedback awaiting acknowledgement.
 */
data class AppState(
    val isLoggedIn: Boolean? = null,
    val pending: List<InvitationLink> = emptyList(),
    val accepting: Boolean = false,
    val notice: InvitationNotice? = null,
)

private data class SessionFailed(val error: UiError) : Event
private data class SessionChanged(val signedIn: Boolean) : Event
private data class InvitationFinished(val notice: InvitationNotice) : Event

@Inject
class SharedViewModel(
    sessionRepository: SessionRepository,
    private val buttons: ButtonRepository,
    private val contacts: ContactRepository,
) : ViewModel(), EventHandler {
    /** Session and invitation queue observed by the application. */
    val viewState: StateFlow<AppState>
        field = MutableStateFlow(AppState())

    init {
        viewModelScope.launch {
            sessionRepository.activeUserIds()
                .retryWhen { failure, attempt ->
                    if (failure !is Exception || failure is CancellationException) throw failure
                    if (attempt == 0L) {
                        onEvent(SessionFailed(failure.reportFailure("Restoring session failed")))
                    }
                    delay(5_000)
                    true
                }
                .collect { onEvent(SessionChanged(it != null)) }
        }
    }

    override fun onEvent(event: Event) {
        val previous = viewState.value
        val next = previous.reduce(event)
        viewState.value = next
        if (!previous.accepting && next.accepting) {
            viewModelScope.launch { accept(next.pending.first()) }
        }
    }

    private suspend fun accept(invitation: InvitationLink) {
        val result = runCatchingExceptions {
            when (invitation) {
                is InvitationLink.Connect -> {
                    contacts.connect(Contact(invitation.userId, invitation.name))
                    InvitationMessage.ContactAdded
                }
                is InvitationLink.Join -> {
                    buttons.join(invitation.buttonId, invitation.name)
                    InvitationMessage.ButtonAdded
                }
                InvitationLink.Invalid.Contact -> InvitationMessage.InvalidContact
                InvitationLink.Invalid.Button -> InvitationMessage.InvalidButton
            }
        }.getOrElse { error ->
            when (error.reportFailure("Accepting invitation failed")) {
                UiError.Server -> InvitationMessage.ServerError
                UiError.State -> InvitationMessage.StateError
                UiError.Input -> if (invitation is InvitationLink.Connect) {
                    InvitationMessage.InvalidContact
                } else {
                    InvitationMessage.InvalidButton
                }
            }
        }
        onEvent(InvitationFinished(InvitationNotice(result)))
    }
}

private fun AppState.reduce(event: Event): AppState {
    val next = when (event) {
        is SessionFailed -> {
            val message = if (event.error == UiError.Server) InvitationMessage.ServerError else InvitationMessage.StateError
            copy(isLoggedIn = false, notice = notice ?: InvitationNotice(message))
        }
        is SessionChanged -> copy(isLoggedIn = event.signedIn)
        is DeepLinkReceived -> {
            val invitation = InvitationLinks.parse(event.link) ?: return this
            if (invitation in pending) this else copy(pending = pending + invitation)
        }
        is InvitationFinished -> copy(accepting = false, pending = pending.drop(1), notice = event.notice)
        InvitationMessageShown -> copy(notice = null)
        else -> this
    }
    val first = next.pending.firstOrNull() ?: return next
    if (next.notice != null || next.accepting) return next
    return if (first is InvitationLink.Invalid || next.isLoggedIn == true) next.copy(accepting = true) else next
}
