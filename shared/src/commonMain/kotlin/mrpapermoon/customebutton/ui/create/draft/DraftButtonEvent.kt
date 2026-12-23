package mrpapermoon.customebutton.ui.create.draft

import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.ui.Event

/**
 * Edits to the unsaved button appearance and text fields.
 */
sealed class DraftButtonEvent : Event {
    /** Selects a symbol independently of the button color. */
    data class IconChanged(val icon: ButtonIcon) : DraftButtonEvent()

    /** Updates the draft background [color]. */
    data class ColorChanged(val color: Int) : DraftButtonEvent()

    /** Replaces the draft title with [text]. */
    data class TitleChanged(val text: String) : DraftButtonEvent()

    /** Replaces the draft action label with [text]. */
    data class ActionChanged(val text: String) : DraftButtonEvent()

    /** Replaces the draft notification message with [text]. */
    data class NotificationChanged(val text: String) : DraftButtonEvent()
}
