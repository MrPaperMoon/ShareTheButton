package mrpapermoon.customebutton.navigation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.MainGraph
import mrpapermoon.customebutton.navigation.NavigationCommand
import mrpapermoon.customebutton.navigation.NavigationViewModel
import mrpapermoon.customebutton.navigation.bottomNavigationTab
import mrpapermoon.customebutton.navigation.buttonViewModel

@Composable
internal fun NavHostController.navigationViewModel(entry: NavBackStackEntry): NavigationViewModel {
    val root = remember(this, entry) { getBackStackEntry<MainGraph>() }
    return viewModel(viewModelStoreOwner = root)
}

internal fun NavHostController.execute(
    request: NavigationViewModel.Request,
    factory: ViewModelProvider.Factory,
) {
    val entry = currentBackStackEntry ?: return
    if (entry.id != request.sourceId || entry.lifecycle.currentState != Lifecycle.State.RESUMED) return

    when (val command = request.command) {
        is NavigationCommand.SelectTab -> {
            val current = entry.destination.bottomNavigationTab ?: return
            if (current.graph == command.graph) return
            navigate(command.graph) {
                popUpTo(graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        is NavigationCommand.Open -> navigate(command.route) {
            command.replace?.let { popUpTo(it) { inclusive = true } }
        }
        is NavigationCommand.ShareExistingButton -> {
            // TODO(MetroDiIssue): Inject the selection when creating ButtonViewModel so navigation only opens the route.
            navigate(ButtonRoute.Share)
            buttonViewModel(factory).selectButton(command.buttonId)
        }
        NavigationCommand.Back -> popBackStack()
    }
}
