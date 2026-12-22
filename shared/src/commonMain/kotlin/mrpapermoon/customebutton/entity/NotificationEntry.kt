package mrpapermoon.customebutton.entity

import kotlinx.serialization.Serializable

/** One row per recipient, regardless of how many devices accepted the same push. */
@Serializable
data class NotificationEntry(
    val id: Long,
    val incoming: Boolean,
    val peerName: String,
    val title: String,
    val message: String,
    val sentAtMillis: Long,
)

@Serializable
data class NotificationPage(
    val items: List<NotificationEntry>,
    val nextBefore: Long? = null,
)
