package mrpapermoon.customebutton

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
import mrpapermoon.customebutton.domain.InvitationLink
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions
import kotlin.time.Duration.Companion.milliseconds

/** Session monitoring and each incoming link have independent collection lifetimes. */
@Inject
class STBActor(
    private val sessionRepository: SessionRepository,
    private val buttons: ButtonRepository,
    private val contacts: ContactRepository,
) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        return when (event) {
            STBEvent.Started -> observeSession()
            is DeepLinkReceived -> accept(event)
            else -> emptyFlow()
        }
    }

    private fun observeSession(): Flow<InternalEvent> {
        return flow {
            sessionRepository.activeUserIds()
                .retryWhen { failure, attempt ->
                    if (failure !is Exception || failure is CancellationException && attempt > 3) throw failure
                    if (attempt == 0L) {
                        val uiError = failure.reportFailure { "Restoring session failed" }
                        emit(STBInternalEvent.SessionFailed(uiError))
                    }
                    delay(5_000.milliseconds)
                    true
                }
                .collect { emit(STBInternalEvent.SessionChanged(it != null)) }
        }
    }

    private fun accept(event: DeepLinkReceived): Flow<InternalEvent> {
        return flow {
            val invitation = InvitationLinks.parse(event.link) ?: return@flow
            val result = runCatchingExceptions {
                if (invitation !is InvitationLink.Invalid) {
                    sessionRepository.activeUserIds().first { it != null }
                }
                when (invitation) {
                    is InvitationLink.Connect -> contacts.connect(Contact(invitation.userId, invitation.name))
                    is InvitationLink.Join -> buttons.join(invitation.buttonId, invitation.name)
                    is InvitationLink.Invalid -> Unit
                }
            }

            val failure = result.exceptionOrNull()?.reportFailure { "Accepting invitation failed" }
            emit(STBInternalEvent.InvitationFinished(invitation, failure))
        }
    }
}
