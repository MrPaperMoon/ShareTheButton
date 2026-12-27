package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.UiError

/** Feedback and navigation for the review screen after validation or saving. */
sealed interface CreateButtonEffect {
    /** Replace the form and review with the invitation for the server-confirmed [button]. */
    data class OpenInvitation(val button: SharedButton) : CreateButtonEffect

    /** Display [error] until [CreateButtonEvent.DismissError], a draft edit or another save. */
    data class ShowError(val error: UiError) : CreateButtonEffect
}
