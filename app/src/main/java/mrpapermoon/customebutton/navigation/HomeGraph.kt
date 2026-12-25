package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigationViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonScreen

@Serializable
internal data object HomeGraph : TabGraph

internal sealed interface HomeRoute : TabRoute {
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
        composable<HomeRoute.CreateButton> { entry ->
            val navigation = controller.navigationViewModel(entry)
            val editor = viewModel<CreateButtonViewModel>(factory = factory)
            LaunchedEffect(entry, editor, navigation) {
                entry.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    navigation.awaitCreation(entry.id, editor.viewState)
                }
            }
            CreateButtonScreen(viewModel = editor, onClose = { navigation.back(entry.id) })
        }
        composable<HomeRoute.ShareButton> { entry ->
            val navigation = controller.navigationViewModel(entry)
            ShareButtonScreen(
                viewModel = viewModel(factory = factory),
                onBack = { navigation.back(entry.id) },
            )
        }
    }
}
