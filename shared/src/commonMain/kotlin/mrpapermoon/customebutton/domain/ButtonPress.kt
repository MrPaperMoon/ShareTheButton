package mrpapermoon.customebutton.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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
    val sentAt: Long? = null,
) {
    init {
        require(listOf(id, sender.userId, recipientId, buttonId).all { Uuid.parseOrNull(it)?.toString() == it })
        require(sender.userId != recipientId)
        require(sender.name.isValidText(80) && title.isValidText(40) && message.isValidText(200))
        require(sentAt == null || sentAt > 0)
    }

    /** Stores the validated fields for a notification tap or restored navigation entry. */
    fun encode(): String = snapshotJson.encodeToString(this)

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
        return 31 * result + sentAt.hashCode()
    }

    companion object {
        private val snapshotJson = Json { ignoreUnknownKeys = true }

        /**
         * Reads a button press without applying presentation options supplied by the sender.
         *
         * Unknown fields are ignored. Missing [sentAt] is allowed, but a supplied time must be a
         * positive Unix timestamp in milliseconds. The caller must match [recipientId] against the
         * active account before displaying the message.
         *
         * ```kotlin
         * val press = ButtonPress.parse(data)
         * val message = press?.takeIf { it.recipientId == activeContactId }?.message
         * ```
         *
         * @param data String fields received from FCM.
         * @return The original message snapshot, or null for a different event or invalid fields.
         */
        fun parse(data: Map<String, String>): ButtonPress? {
            if (data["type"] != "button_press") return null
            val senderId = data["senderId"] ?: return null
            val senderName = data["senderName"] ?: return null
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
                    sentAt = sentAt,
                )
            }
        }

        /**
         * Restores a saved press and checks its fields again. Extra fields from earlier releases
         * are ignored. Invalid snapshots return null and must not open a destination.
         */
        fun decode(encoded: String): ButtonPress? = validated {
            snapshotJson.decodeFromString<ButtonPress>(encoded)
        }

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
