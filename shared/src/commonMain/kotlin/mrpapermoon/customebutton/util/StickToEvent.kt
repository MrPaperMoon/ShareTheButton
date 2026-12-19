package mrpapermoon.customebutton.util

import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

/**
 * Checks that [event] belongs to the event type [E] accepted by this handler.
 * The caller can use [event] as [E] after the check.
 *
 * @throws IllegalArgumentException if [event] is not an instance of [E].
 */
@OptIn(ExperimentalContracts::class)
inline fun <reified E : Event> EventHandler.stickToEvent(event: Event) {
    contract {
        returns() implies (event is E)
    }

    if (event !is E) throw IllegalArgumentException("${this::class.simpleName} supports only ${E::class} type, but $event was received")
}
