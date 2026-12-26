package mrpapermoon.customebutton.ui.create

/**
 * Navigation and save status for the button creation wizard.
 *
 * The platform stores editable fields separately in [mrpapermoon.customebutton.ButtonUiState].
 *
 * @property step Active wizard step.
 * @property enabled Whether the user can edit the draft. Controls stay disabled after a successful save.
 */
data class CreateButtonViewState(
    val step: CreateButtonStep = CreateButtonStep.entries.first(),
    val enabled: Boolean = true,
) {
    /** Whether a previous step exists. */
    val canGoBack: Boolean
        get() = step.ordinal != 0

    /** Whether another step follows. */
    val canGoNext: Boolean
        get() = step.ordinal != CreateButtonStep.entries.lastIndex
}
