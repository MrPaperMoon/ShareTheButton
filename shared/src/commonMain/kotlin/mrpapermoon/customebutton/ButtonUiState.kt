package mrpapermoon.customebutton

import mrpapermoon.customebutton.entity.ButtonIcon

/**
 * Holds the fields being edited before a button exists in storage.
 *
 * The wizard starts with an initial color and empty texts. The reducer replaces
 * these values as the user edits them, while [mrpapermoon.customebutton.ui.create.CreateButtonViewState]
 * owns step selection and save status.
 *
 * @property color Background as packed sRGB ARGB.
 * @property title List label.
 * @property actionText Action label.
 * @property notificationText Draft message.
 * @property icon Symbol for the notification and its expanded view.
 */
data class ButtonUiState(
    val color: Int = 0xFFF4A7C1.toInt(),
    val title: String = "",
    val actionText: String = "",
    val notificationText: String = "",
    val icon: ButtonIcon = ButtonIcon.Message,
) {

    /** Whether any required text is missing. */
    val hasEmptyFields: Boolean
        get() = title.isBlank() || actionText.isBlank() || notificationText.isBlank()
}
