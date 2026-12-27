package mrpapermoon.customebutton.ui.create

/**
 * Save status shared by the form and review.
 *
 * The platform stores editable fields separately in [mrpapermoon.customebutton.ButtonUiState].
 *
 * @property enabled Whether the user can edit, confirm or go back. A successful save stays locked
 * until [CreateButtonEffect.OpenInvitation] replaces both screens.
 */
data class CreateButtonViewState(
    val enabled: Boolean = true,
)
