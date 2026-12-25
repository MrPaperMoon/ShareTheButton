package mrpapermoon.customebutton.navigation

import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.share.ShareButtonScreen

@Serializable
internal data object HomeGraph : TabGraph

internal sealed interface HomeRoute {
    @Serializable
    data object Buttons : HomeRoute

    @Serializable
    data object CreateButton : HomeRoute

    @Serializable
    data class ShareButton(val buttonId: String) : HomeRoute
}

internal fun NavGraphBuilder.homeGraph(
    controller: NavHostController,
    factory: ViewModelProvider.Factory,
    listModifier: Modifier,
) {
    navigation<HomeGraph>(startDestination = HomeRoute.Buttons) {
        composable<HomeRoute.Buttons> { entry ->
            HomeScreen(
                viewModel = viewModel(factory = factory),
                modifier = listModifier,
                onCreateButton = dropUnlessResumed { controller.navigate(HomeRoute.CreateButton) },
                onShareButton = { buttonId ->
                    if (controller.currentBackStackEntry === entry) {
                        controller.navigate(HomeRoute.ShareButton(buttonId))
                    }
                },
            )
        }
        composable<HomeRoute.CreateButton> { entry ->
            CreateButtonScreen(
                viewModel = viewModel(factory = factory),
                onClose = dropUnlessResumed { controller.popBackStack() },
                onCreated = { buttonId ->
                    if (controller.currentBackStackEntry === entry) {
                        controller.navigate(HomeRoute.ShareButton(buttonId)) {
                            popUpTo<HomeRoute.CreateButton> { inclusive = true }
                        }
                    }
                },
            )
        }
        composable<HomeRoute.ShareButton> {
            ShareButtonScreen(
                viewModel = viewModel(factory = factory),
                onBack = dropUnlessResumed { controller.popBackStack() },
            )
        }
    }
}
