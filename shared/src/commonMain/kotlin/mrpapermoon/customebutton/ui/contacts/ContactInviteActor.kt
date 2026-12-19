package mrpapermoon.customebutton.ui.contacts

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.ui.share.ContactInviteInternalEvent
import mrpapermoon.customebutton.ui.share.InvitationActor
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.InvitationInternalEvent
import mrpapermoon.customebutton.util.runCatchingExceptions

@Inject
class ContactInviteActor(
    private val repository: ContactRepository,
    private val qrGenerator: QrGenerator,
    private val invitation: InvitationActor,
) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        return when (event) {
            InvitationEvent.Started, InvitationEvent.Retry -> prepare()
            else -> invitation.act(event)
        }
    }

    private fun prepare(): Flow<InternalEvent> {
        return flow {
            val result = runCatchingExceptions {
                val person = repository.myContact()
                val link = InvitationLinks.connect(person.userId, person.name)
                emit(ContactInviteInternalEvent.Prepared(person, link, null))
                val qr = qrGenerator.generate(link)
                emit(ContactInviteInternalEvent.Prepared(person, link, qr))
            }

            result.getOrElse { error ->
                val failure = error.reportFailure { "Preparing contact invitation failed" }
                emit(InvitationInternalEvent.PreparationFailed(failure))
            }
        }
    }
}
