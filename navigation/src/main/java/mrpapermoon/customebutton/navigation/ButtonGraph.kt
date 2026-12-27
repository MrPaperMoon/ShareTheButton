package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigator

@Serializable
internal data object ButtonGraph : HomeRoute

internal fun NavGraphBuilder.buttonGraph(controller: NavHostController, screens: TabScreens) {
    navigation<ButtonGraph>(startDestination = ButtonRoute.Create) {
        composable<ButtonRoute.Create> { entry ->
            screens.CreateButton(controller.navigator(entry))
        }
        composable<ButtonRoute.Review> { entry ->
            val editor = remember(controller, entry) { controller.getBackStackEntry<ButtonRoute.Create>() }
            screens.ReviewButton(controller.navigator(entry), editor, controller.buttonOwner(entry))
        }
        composable<ButtonRoute.Share> { entry ->
            val route = remember(entry) { entry.toRoute<ButtonRoute.Share>() }
            screens.ShareButton(controller.navigator(entry), controller.buttonOwner(entry), route)
        }
    }
}

@Composable
private fun NavHostController.buttonOwner(entry: NavBackStackEntry): NavBackStackEntry =
    remember(this, entry) { getBackStackEntry<ButtonGraph>() }
