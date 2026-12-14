package mrpapermoon.customebutton.ui.welcome

import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.UiError

/** Actions supported by the welcome screen. */
sealed class WelcomeEvent : Event {
    /** @property enterMode Authentication method chosen by the user. */
    data class SignIn(val enterMode: WelcomeEnterMode) : WelcomeEvent()
    internal data object SignedIn : WelcomeEvent()
    internal data class Failed(val error: UiError) : WelcomeEvent()
    data object ErrorShown : WelcomeEvent()
}
