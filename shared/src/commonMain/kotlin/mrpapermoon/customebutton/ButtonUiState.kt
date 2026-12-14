package mrpapermoon.customebutton

import mrpapermoon.customebutton.ui.create.BUTTON_LIMIT
import mrpapermoon.customebutton.ui.create.NOTIFICATION_LIMIT

/**
 * Holds the fields being edited before a button exists in storage.
 *
 * The wizard starts with an initial color and empty texts. The reducer replaces
 * these values as the user edits them, while [mrpapermoon.customebutton.ui.create.CreateButtonViewState]
 * owns step selection and save status. [dataIsValid] validates the draft fields. The ViewModel assigns an ID when saving the draft.
 *
 * @property color Background as packed sRGB ARGB.
 * @property title List label.
 * @property actionText Action label.
 * @property notificationText Draft message.
 */
data class ButtonUiState(
    val color: Int = 0xFFF4A7C1.toInt(),
    val title: String = "",
    val actionText: String = "",
    val notificationText: String = "",
) {

    /** Whether any required text is missing. */
    val hasEmptyFields: Boolean
        get() = title.isBlank() || actionText.isBlank() || notificationText.isBlank()

    /** All required fields are present and within their length limits. */
    val dataIsValid: Boolean
        get() = !hasEmptyFields && title.length <= BUTTON_LIMIT &&
            actionText.length <= BUTTON_LIMIT && notificationText.length <= NOTIFICATION_LIMIT
}
