package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.UiError

/** UI work requested by the editor after validation or a save result. */
sealed interface CreateButtonEffect {
    /** Replace the active editor using the confirmed [button] for the first invitation. */
    data class OpenInvitation(val button: SharedButton) : CreateButtonEffect

    /** Display [error] until [CreateButtonEvent.DismissError] or another save. */
    data class ShowError(val error: UiError) : CreateButtonEffect
}
