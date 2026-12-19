package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.Event

/**
 * Captures the completed draft when the user confirms the form. Validation and persistence
 * use this same snapshot even if collection starts after the platform processes another input.
 */
internal data class SaveDraft(val draft: ButtonUiState) : Event
