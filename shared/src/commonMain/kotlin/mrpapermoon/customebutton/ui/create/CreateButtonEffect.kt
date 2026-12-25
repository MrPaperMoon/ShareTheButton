package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.UiError

/** UI work requested by the editor after validation or a save result. */
sealed interface CreateButtonEffect {
    /** Replace the editor once it is active. Leaving the editor consumes this effect. */
    data object OpenInvitation : CreateButtonEffect

    /** Display [error] until [CreateButtonEvent.DismissError] or another save. */
    data class ShowError(val error: UiError) : CreateButtonEffect
}
