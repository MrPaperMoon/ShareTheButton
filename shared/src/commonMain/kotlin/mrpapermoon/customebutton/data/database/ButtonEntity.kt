package mrpapermoon.customebutton.data.database

import androidx.annotation.ColorInt
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.entity.SharedButton

/**
 * Represents a local button row in Room.
 *
 * The row keeps ownership alongside the button's
 * visual data. [toButton] maps only the display data to the shared model.
 *
 * @property id Primary key.
 * @property color Packed ARGB.
 * @property title List label.
 * @property actionText Action label.
 * @property notificationText Preview message.
 * @property isOwned Local ownership.
 * @property icon Notification symbol selected by the creator.
 */
@Entity(tableName = "buttons")
data class ButtonEntity(
    @PrimaryKey val id: String,
    @ColorInt val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String,
    val isOwned: Boolean = true,
    @ColumnInfo(defaultValue = "'Message'") val icon: ButtonIcon = ButtonIcon.Message,
) {
    /** Returns the shared button model. */
    fun toButton(): SharedButton = SharedButton(id, color, title, actionText, notificationText, icon)
}

/**
 * Converts a button into a row for the local database.
 *
 * @receiver Button whose color is encoded as a packed ARGB Int.
 * @param isOwned Whether the row represents an owned button.
 * @return The corresponding Room row.
 */
fun SharedButton.toEntity(isOwned: Boolean = true): ButtonEntity =
    ButtonEntity(id, color, title, actionText, notificationText, isOwned, icon)
