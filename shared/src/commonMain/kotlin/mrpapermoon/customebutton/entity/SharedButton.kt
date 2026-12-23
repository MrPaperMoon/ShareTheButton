package mrpapermoon.customebutton.entity

import kotlinx.serialization.Serializable

/**
 * Shared button model passed across repository and presentation boundaries.
 *
 * Describes button identity, appearance and action text. The color is a packed sRGB ARGB value.
 *
 * The same model is used for a freshly created button and one loaded by a backend.
 * The same ID identifies this button in local storage, the API and invitation links.
 *
 * @property id Button identifier.
 * @property color Background as packed sRGB ARGB.
 * @property title List label.
 * @property actionText Action label.
 * @property notificationText Preview message.
 * @property icon Notification symbol, neutral for buttons created before icon selection.
 */
@Serializable
data class SharedButton(
    val id: String,
    val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String,
    val icon: ButtonIcon = ButtonIcon.Message,
) {
    val isStub: Boolean
        get() = id == NO_ID

    companion object {
        private const val NO_ID = "NO_ID"

        fun stub() = SharedButton(
            id = NO_ID,
            color = 0xFF00FFFF.toInt(),
            title = "",
            actionText = "",
            notificationText = "",
        )
    }
}
