package mrpapermoon.customebutton.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigator

@Serializable
internal data object HomeGraph : TabGraph

internal fun NavGraphBuilder.homeGraph(
    controller: NavHostController,
    screens: TabScreens,
    listModifier: Modifier,
) {
    navigation<HomeGraph>(startDestination = HomeRoute.Buttons) {
        composable<HomeRoute.Buttons> { entry ->
            val navigation = controller.navigator(entry)
            screens.Buttons(navigation, listModifier.blockGesturesOnExit(navigation))
        }
        buttonGraph(controller, screens)
    }
}
