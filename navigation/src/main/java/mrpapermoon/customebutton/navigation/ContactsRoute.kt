package mrpapermoon.customebutton.navigation

import kotlinx.serialization.Serializable

/** Destinations in the contacts tab. */
sealed interface ContactsRoute : TabRoute {
    /** The root list. */
    @Serializable
    data object People : ContactsRoute

    /** The contact invitation. */
    @Serializable
    data object Invite : ContactsRoute
}
