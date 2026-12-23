package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.UiError

/**
 * Save status shared by the form and review page. The draft has its own observable snapshot.
 *
 * @property enabled Whether edits, confirmation and Back are allowed. A completed save stays locked.
 * @property createdButtonId ID of the saved button, or `null` until the save succeeds.
 * @property error Validation or save failure awaiting acknowledgement.
 */
data class CreateButtonViewState(
    val enabled: Boolean = true,
    val createdButtonId: String? = null,
    val error: UiError? = null,
) {
    /** Whether confirmation is waiting for the repository result. */
    val isSaving: Boolean
        get() = !enabled && createdButtonId == null
}
