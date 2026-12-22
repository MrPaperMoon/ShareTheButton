package mrpapermoon.customebutton.ui.profile

import mrpapermoon.customebutton.entity.UserProfile
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.UiError

enum class ProfileEditor { Setup, Name, Status, Avatar }

data class ProfileViewState(
    val profile: UserProfile? = null,
    val editor: ProfileEditor? = null,
    val busy: Boolean = false,
    val error: UiError? = null,
) {
    val ready: Boolean get() = profile?.setupCompleted == true
}

sealed interface ProfileEvent : Event {
    data object Load : ProfileEvent
    data class Edit(val field: ProfileEditor) : ProfileEvent
    data class Save(val draft: UserProfile) : ProfileEvent
    data object Cancel : ProfileEvent
    data object Skip : ProfileEvent
}
