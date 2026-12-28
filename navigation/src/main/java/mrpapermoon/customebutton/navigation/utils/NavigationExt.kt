package mrpapermoon.customebutton.navigation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import mrpapermoon.customebutton.navigation.MainGraph
import mrpapermoon.customebutton.navigation.NavigationCommand
import mrpapermoon.customebutton.navigation.NavigationViewModel
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.navigation.bottomNavigationTab

@Composable
internal fun NavHostController.navigationViewModel(entry: NavBackStackEntry): NavigationViewModel {
    val root = remember(this, entry) { getBackStackEntry<MainGraph>() }
    return viewModel(viewModelStoreOwner = root)
}

@Composable
internal fun NavHostController.navigator(entry: NavBackStackEntry): Navigator {
    val navigation = navigationViewModel(entry)
    return remember(this, navigation, entry) {
        navigation.forEntry(entry.id) { currentBackStackEntry === entry }
    }
}

internal fun NavHostController.execute(request: NavigationViewModel.Request) {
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
        NavigationCommand.Back -> popBackStack()
    }
}
