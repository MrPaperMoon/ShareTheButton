package mrpapermoon.customebutton

/**
 * Holds the fields being edited before a button exists in storage.
 *
 * Form and review share these values until the user leaves creation or saves successfully.
 * [mrpapermoon.customebutton.ui.create.CreateButtonViewState] owns the separate save status.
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
}
