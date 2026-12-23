package mrpapermoon.customebutton.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Stable button symbols. Each client maps the same value to its own notification assets. */
@Serializable
enum class ButtonIcon {
    @SerialName("message")
    Message,

    @SerialName("heart")
    Heart,

    @SerialName("work")
    Work;

    companion object {
        /** Legacy buttons and pushes predate icon selection. */
        fun fromWire(value: String?): ButtonIcon? = when (value) {
            null, "message" -> Message
            "heart" -> Heart
            "work" -> Work
            else -> null
        }
    }
}
