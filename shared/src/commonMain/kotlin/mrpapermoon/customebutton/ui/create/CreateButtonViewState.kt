package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.UiError

/**
 * Navigation and save status for the button creation wizard.
 *
 * The platform stores editable fields separately in [mrpapermoon.customebutton.ButtonUiState].
 *
 * @property step Active wizard step.
 * @property enabled Whether the user can edit the draft. Controls stay disabled after a successful save.
 * @property createdButtonId ID of the saved button, or `null` until the save succeeds.
 * @property error Validation or save failure awaiting acknowledgement.
 */
data class CreateButtonViewState(
    val step: CreateButtonStep = CreateButtonStep.entries.first(),
    val enabled: Boolean = true,
    val createdButtonId: String? = null,
    val error: UiError? = null,
) {
    /** Whether the wizard is waiting for a save result. */
    val isSaving: Boolean
        get() = !enabled && createdButtonId == null

    /** Whether a previous step exists. */
    val canGoBack: Boolean
        get() = step.ordinal != 0

    /** Whether another step follows. */
    val canGoNext: Boolean
        get() = step.ordinal != CreateButtonStep.entries.lastIndex
}
