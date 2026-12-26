package mrpapermoon.customebutton.navigation

import kotlinx.serialization.Serializable

internal sealed interface HomeRoute : TabRoute {
    @Serializable
    data object Buttons : HomeRoute
}
