package backend

/**
 * @property button Button snapshot selected by [Store.preparePush].
 * @property devices Eligible installations at that same point in time, possibly empty.
 */
data class PushDelivery(val button: Button, val devices: List<PushDevice>)
