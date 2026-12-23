package mrpapermoon.customebutton.entity

import kotlinx.serialization.Serializable

/** Opaque ARGB colors and plain Unicode content, including icons and emoji sequences. */
@Serializable
data class Avatar(val background: Int, val foreground: Int, val text: String)

@Serializable
data class UserProfile(
    val name: String,
    val status: String,
    val avatar: Avatar,
    val setupCompleted: Boolean,
)

object ProfileLimits {
    const val NAME = 16
    const val STATUS = 48
    const val AVATAR = 16
}
