package mrpapermoon.customebutton.navigation

import kotlinx.serialization.Serializable

/** Destinations that share one button graph entry. */
sealed interface ButtonRoute : TabRoute {
    /** Start a new draft. */
    @Serializable
    data object Create : ButtonRoute

    /** [buttonId] identifies a direct entry from the list. The editor already owns its result. */
    @Serializable
    data class Share(val buttonId: String? = null) : ButtonRoute
}
