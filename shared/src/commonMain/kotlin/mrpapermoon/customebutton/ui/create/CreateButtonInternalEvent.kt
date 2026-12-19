package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.InternalEvent

internal sealed interface CreateButtonInternalEvent : InternalEvent {
    data class Saved(val id: String) : CreateButtonInternalEvent
}
