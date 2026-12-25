package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigationViewModel
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonScreen

@Serializable
internal data object ButtonGraph : HomeRoute

internal sealed interface ButtonRoute : TabRoute {
    @Serializable
    data object Create : ButtonRoute

    @Serializable
    data object Share : ButtonRoute
}

internal fun NavGraphBuilder.buttonGraph(
    controller: NavHostController,
    factory: ViewModelProvider.Factory,
) {
    navigation<ButtonGraph>(startDestination = ButtonRoute.Create) {
        composable<ButtonRoute.Create> { entry ->
            val navigation = controller.navigationViewModel(entry)
            val button = controller.buttonViewModel(entry, factory)
            LaunchedEffect(entry, button, navigation) {
                entry.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    navigation.awaitCreation(entry.id, button.creationState)
                }
            }
            CreateButtonScreen(viewModel = button, onClose = { navigation.back(entry.id) })
        }
        composable<ButtonRoute.Share> { entry ->
            val navigation = controller.navigationViewModel(entry)
            ShareButtonScreen(
                viewModel = controller.buttonViewModel(entry, factory),
                onBack = { navigation.back(entry.id) },
            )
        }
    }
}

@Composable
private fun NavHostController.buttonViewModel(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
): ButtonViewModel = remember(this, entry, factory) { buttonViewModel(factory) }

internal fun NavHostController.buttonViewModel(factory: ViewModelProvider.Factory): ButtonViewModel {
    val owner = getBackStackEntry<ButtonGraph>()
    val button = ViewModelProvider.create(owner, factory)[ButtonViewModel::class]
    button.attach(owner.savedStateRegistry)
    return button
}
