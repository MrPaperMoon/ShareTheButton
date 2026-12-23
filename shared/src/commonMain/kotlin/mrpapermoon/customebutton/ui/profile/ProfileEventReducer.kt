package mrpapermoon.customebutton.ui.profile

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.repository.ProfilePatch
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/** A session owns one profile. Only a server response can dismiss the initial form. */
class ProfileEventReducer(
    private val accountId: String,
    state: StateAccess<ProfileViewState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ProfileViewState>(state, actor, scope) {
    override fun reduce(event: Event) {
        val current = state()
        if (current.busy) return
        when (event) {
            ProfileEvent.Load -> if (current.profile == null) request()
            is ProfileEvent.Edit -> if (current.ready && current.editor == null && event.field != ProfileEditor.Setup) {
                state.update { it.copy(editor = event.field) }
            }
            ProfileEvent.Cancel -> if (current.ready) state.update { it.copy(editor = null, error = null) }
            ProfileEvent.Skip -> if (current.editor == ProfileEditor.Setup) request(ProfilePatch(skip = true))
            is ProfileEvent.Save -> {
                val draft = event.draft
                val patch = when (current.editor) {
                    ProfileEditor.Setup -> ProfilePatch(draft.name.trim(), draft.status.trim(), draft.avatar)
                    ProfileEditor.Name -> ProfilePatch(name = draft.name.trim())
                    ProfileEditor.Status -> ProfilePatch(status = draft.status.trim())
                    ProfileEditor.Avatar -> ProfilePatch(avatar = draft.avatar)
                    null -> return
                }
                request(patch)
            }
        }
    }

    private fun request(patch: ProfilePatch? = null) {
        state.update { it.copy(busy = true, error = null) }
        act(ProfileRequest(accountId, patch))
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (result) {
            is ProfileReceived -> state.update {
                ProfileViewState(
                    profile = result.profile,
                    editor = if (result.profile.setupCompleted) null else ProfileEditor.Setup,
                )
            }
            is ProfileFailed -> state.update { it.copy(busy = false, error = result.error) }
        }
    }
}
