package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError

internal sealed interface CreateButtonInternalEvent : InternalEvent {
    data class Saved(val button: SharedButton) : CreateButtonInternalEvent
    data class Failed(val error: UiError) : CreateButtonInternalEvent
}
