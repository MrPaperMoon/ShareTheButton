package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.entity.SharedButton

/** Identifies the button to share and whether this visit already has a confirmed save result. */
sealed interface ButtonSelection {
    /** Used for both the invitation link and the press action. */
    val id: String

    /** A successful save supplies the complete button for the first invitation. */
    data class Created(val button: SharedButton) : ButtonSelection {
        override val id: String get() = button.id
    }

    /** Opening from the list or restoring a process requires a fresh lookup. */
    data class Existing(override val id: String) : ButtonSelection
}
