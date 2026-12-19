package mrpapermoon.customebutton.ui.share

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase
import mrpapermoon.customebutton.util.runCatchingExceptions

/**
 * Executes link actions shared by the contact and button invitation screens.
 *
 * The platform supplies clipboard and sharing implementations. Both receive the link
 * captured by the UI and checked by the reducer, so this actor needs no reference to
 * a native ViewModel or its current screen snapshot.
 */
@Inject
class InvitationActor(
    private val clipboard: ClipboardRepository,
    private val shareInvitation: ShareInvitationUseCase,
) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        return flow {
            when (event) {
                is InvitationEvent.OnCopyClick -> {
                    emit(clipboard.copyInvitationLink(event.link))
                }

                is InvitationEvent.OnShareClick -> {
                    runCatchingExceptions { shareInvitation(event.link) }
                        .onFailure { failure ->
                            val error = failure.reportFailure { "Sharing invitation failed" }
                            emit(InvitationInternalEvent.ActionFailed(error, cause = failure))
                        }
                }
            }
        }
    }
}
