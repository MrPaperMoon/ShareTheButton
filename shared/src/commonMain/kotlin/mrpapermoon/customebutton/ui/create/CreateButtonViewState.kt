package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.UiError

/**
 * Navigation and save status for the button creation wizard.
 *
 * The platform stores editable fields separately in [mrpapermoon.customebutton.ButtonUiState].
 *
 * @property step Active wizard step.
 * @property enabled Whether the user can edit the draft. Controls stay disabled after a successful save.
 * @property createdButton Published button for the invitation, or `null` until the save succeeds.
 * @property effect Pending feedback or a request to show the invitation after saving.
 */
data class CreateButtonViewState(
    val step: CreateButtonStep = CreateButtonStep.entries.first(),
    val enabled: Boolean = true,
    val createdButton: SharedButton? = null,
    val effect: CreateButtonEffect? = null,
) {
    /** Validation or save failure awaiting acknowledgement. */
    val error: UiError?
        get() = (effect as? CreateButtonEffect.ShowError)?.error

    /** Whether the wizard is waiting for a save result. */
    val isSaving: Boolean
        get() = !enabled && createdButton == null

    /** Whether a previous step exists. */
    val canGoBack: Boolean
        get() = step.ordinal != 0

    /** Whether another step follows. */
    val canGoNext: Boolean
        get() = step.ordinal != CreateButtonStep.entries.lastIndex
}
