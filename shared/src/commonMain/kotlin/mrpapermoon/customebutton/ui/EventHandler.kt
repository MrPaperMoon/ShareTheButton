package mrpapermoon.customebutton.ui

import mrpapermoon.customebutton.logging.logBreadcrumb

/** Receives events from the platform UI. */
interface EventHandler {

    /** Handles [event]. The default implementation records a diagnostic breadcrumb. */
    fun onEvent(event: Event) {
        logBreadcrumb { event::class.simpleName ?: "Event" }
    }

    companion object : EventHandler
}
