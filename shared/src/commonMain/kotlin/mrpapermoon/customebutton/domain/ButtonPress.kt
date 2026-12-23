package mrpapermoon.customebutton.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.repository.Contact
import kotlin.uuid.Uuid

/**
 * Immutable notification snapshot. Both the push and restored navigation state must pass the same checks.
 *
 * @property id Public event ID shared by devices that received the same press.
 * @property sender Public contact at send time.
 * @property recipientId Public contact ID of the intended account.
 * @property buttonId ID of the shared button.
 * @property title Button title at send time.
 * @property message Text to show in the notification and its expanded view.
 * @property color Packed ARGB accent.
 * @property icon Symbol selected by the button creator.
 * @property sentAt Server time in Unix milliseconds, absent on legacy notifications.
 */
@Serializable
class ButtonPress private constructor(
    val id: String,
    val sender: Contact,
    val recipientId: String,
    val buttonId: String,
    val title: String,
    val message: String,
    val color: Int,
    val icon: ButtonIcon = ButtonIcon.Message,
    val sentAt: Long? = null,
) {
    init {
        require(listOf(id, sender.userId, recipientId, buttonId).all { Uuid.parseOrNull(it)?.toString() == it })
        require(sender.userId != recipientId)
        require(sender.name.isValidText(80) && title.isValidText(40) && message.isValidText(200))
        require(sentAt == null || sentAt > 0)
    }

    fun encode(): String = Json.encodeToString(this)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ButtonPress) return false
        return id == other.id &&
            sender == other.sender &&
            recipientId == other.recipientId &&
            buttonId == other.buttonId &&
            title == other.title &&
            message == other.message &&
            color == other.color &&
            icon == other.icon &&
            sentAt == other.sentAt
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + sender.hashCode()
        result = 31 * result + recipientId.hashCode()
        result = 31 * result + buttonId.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + message.hashCode()
        result = 31 * result + color
        result = 31 * result + icon.hashCode()
        return 31 * result + sentAt.hashCode()
    }

    companion object {
        /** Returns null for a malformed payload or another type of FCM event. */
        fun parse(data: Map<String, String>): ButtonPress? {
            if (data["type"] != "button_press") return null
            val senderId = data["senderId"] ?: return null
            val senderName = data["senderName"] ?: return null
            val icon = ButtonIcon.fromWire(data["icon"]) ?: return null
            val sentAt = data["sentAt"]?.let { it.toLongOrNull() ?: return null }
            return validated {
                ButtonPress(
                    id = data["pressId"] ?: return null,
                    sender = Contact(senderId, senderName),
                    recipientId = data["recipientId"] ?: return null,
                    buttonId = data["buttonId"] ?: return null,
                    title = data["title"] ?: return null,
                    message = data["notificationText"] ?: return null,
                    color = data["color"]?.toIntOrNull() ?: return null,
                    icon = icon,
                    sentAt = sentAt,
                )
            }
        }

        /** Returns null if the stored snapshot cannot safely be restored. */
        fun decode(encoded: String): ButtonPress? = validated { Json.decodeFromString<ButtonPress>(encoded) }

        private inline fun validated(block: () -> ButtonPress): ButtonPress? {
            return try {
                block()
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private fun String.isValidText(limit: Int) = isNotBlank() && length <= limit && none(Char::isISOControl)
    }
}
