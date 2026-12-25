package mrpapermoon.customebutton.navigation

import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigationViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel

@Serializable
internal data object HomeGraph : TabGraph

internal sealed interface HomeRoute : TabRoute {
    @Serializable
    data object Buttons : HomeRoute
}

internal fun NavGraphBuilder.homeGraph(
    controller: NavHostController,
    factory: ViewModelProvider.Factory,
    home: HomeViewModel,
    listModifier: Modifier,
) {
    navigation<HomeGraph>(startDestination = HomeRoute.Buttons) {
        composable<HomeRoute.Buttons> { entry ->
            val navigation = controller.navigationViewModel(entry)
            HomeScreen(
                viewModel = home,
                modifier = listModifier,
                onCreateButton = { navigation.createButton(entry.id) },
                onShareButton = { navigation.shareButton(entry.id, it) },
            )
        }
        buttonGraph(controller, factory)
    }
}
