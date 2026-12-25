package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.InternalEvent

internal sealed interface CreateButtonInternalEvent : InternalEvent {
    data class Saved(val button: SharedButton) : CreateButtonInternalEvent
}
