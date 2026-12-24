package mrpapermoon.customebutton.entity

/**
 * Shared button model passed across repository and presentation boundaries.
 *
 * Describes button identity, appearance and action text. The color is a packed sRGB ARGB value.
 *
 * The same model is used for a freshly created button and one loaded by a backend.
 * The same ID identifies this button in storage and invitation links.
 *
 * @property id Button identifier.
 * @property color Background as packed sRGB ARGB.
 * @property title List label.
 * @property actionText Action label.
 * @property notificationText Message sent to recipients on a press.
 */
@kotlinx.serialization.Serializable
data class SharedButton(
    val id: String,
    val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String,
)
