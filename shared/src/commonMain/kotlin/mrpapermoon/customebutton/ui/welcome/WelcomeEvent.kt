package mrpapermoon.customebutton.ui.welcome

import mrpapermoon.customebutton.ui.Event

/** Sign-in requests and feedback acknowledgements from the welcome screen. */
sealed interface WelcomeEvent : Event {
    data class SignIn(val enterMode: WelcomeEnterMode) : WelcomeEvent
    data object ErrorShown : WelcomeEvent
}
