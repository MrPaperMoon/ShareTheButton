package mrpapermoon.customebutton.navigation

import kotlinx.serialization.Serializable

/** Button destinations in the home tab. */
sealed interface ButtonRoute : TabRoute {
    /** Start a new draft. */
    @Serializable
    data object Create : ButtonRoute

    /** Preview the draft owned by the current [Create] entry. */
    @Serializable
    data object Review : ButtonRoute

    /** Both the list and the review open the invitation for [buttonId]. */
    @Serializable
    data class Share(val buttonId: String) : ButtonRoute
}
