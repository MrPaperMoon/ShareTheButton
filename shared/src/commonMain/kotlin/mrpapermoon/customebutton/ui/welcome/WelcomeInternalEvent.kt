package mrpapermoon.customebutton.ui.welcome

import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError

internal sealed interface WelcomeInternalEvent : InternalEvent {
    data object SignedIn : WelcomeInternalEvent
    data class Failed(val error: UiError) : WelcomeInternalEvent
}
