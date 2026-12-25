package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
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
            val button = controller.buttonViewModel(entry, factory)
            // The invitation keeps its own recovery copy in case Android recreates the process.
            val restoredId by rememberSaveable { mutableStateOf(button.buttonId) }
            LaunchedEffect(entry, button) {
                if (!button.prepareInvitation(restoredId)) {
                    entry.lifecycle.withResumed { navigation.back(entry.id) }
                }
            }
            ShareButtonScreen(viewModel = button, onBack = { navigation.back(entry.id) })
        }
    }
}

internal fun NavHostController.openExistingButton(id: String, factory: ViewModelProvider.Factory) {
    navigate(ButtonRoute.Share)
    buttonViewModel(factory).selectButton(id)
}

@Composable
private fun NavHostController.buttonViewModel(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
): ButtonViewModel = remember(this, entry, factory) { buttonViewModel(factory) }

private fun NavHostController.buttonViewModel(factory: ViewModelProvider.Factory): ButtonViewModel {
    val owner = getBackStackEntry<ButtonGraph>()
    return ViewModelProvider.create(owner, factory)[ButtonViewModel::class]
}
