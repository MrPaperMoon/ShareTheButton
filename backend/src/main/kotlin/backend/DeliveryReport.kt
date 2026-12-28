package backend

import kotlinx.serialization.Serializable

/**
 * @property accepted Number of installations for which FCM accepted the press.
 * @property failed Number of unsuccessful sends, including expired registrations.
 */
@Serializable
internal data class DeliveryReport(val accepted: Int, val failed: Int)
