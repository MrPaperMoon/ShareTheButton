package mrpapermoon.customebutton.repository

import kotlinx.serialization.Serializable

/**
 * Counts device notification attempts for one [PressButton] call.
 *
 * @property accepted Notifications accepted by the push provider. Acceptance does not confirm display.
 * @property failed Notifications the provider could not accept, including those sent to unregistered devices.
 */
@Serializable
data class DeliveryReport(val accepted: Int, val failed: Int)
