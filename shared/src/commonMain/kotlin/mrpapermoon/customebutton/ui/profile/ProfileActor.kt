package mrpapermoon.customebutton.ui.profile

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.entity.UserProfile
import mrpapermoon.customebutton.repository.ProfilePatch
import mrpapermoon.customebutton.repository.ProfileRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

internal data class ProfileRequest(val accountId: String, val patch: ProfilePatch? = null) : Event
internal data class ProfileReceived(val profile: UserProfile) : InternalEvent
internal data class ProfileFailed(val error: UiError) : InternalEvent

@Inject
class ProfileActor(private val repository: ProfileRepository) : Actor {
    override fun act(event: Event): Flow<InternalEvent> = flow {
        if (event !is ProfileRequest) return@flow
        val result = runCatchingExceptions {
            if (event.patch == null) repository.load(event.accountId)
            else repository.update(event.accountId, event.patch)
        }
        emit(result.fold(::ProfileReceived) { ProfileFailed(it.reportFailure { "Profile request failed" }) })
    }
}
