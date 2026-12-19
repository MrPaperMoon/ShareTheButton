package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.UiError

/** Feedback requested by the save operation and acknowledged by the native screen. */
internal sealed interface CreateButtonEffect : CreateButtonInternalEvent {
    data class ShowError(val error: UiError) : CreateButtonEffect
}
