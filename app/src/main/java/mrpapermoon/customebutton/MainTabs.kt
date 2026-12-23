package mrpapermoon.customebutton

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.widget.MainNavigationBar

/** Owns horizontal tab changes independently of full-screen navigation. */
@Composable
internal fun MainTabs(factory: ViewModelProvider.Factory) {
    // The tab entry retains its own saved state even while only an invitation is composed.
    val controller = rememberNavController()
    val current by controller.currentBackStackEntryAsState()
    val selected = if (current?.destination?.route == Screen.Contacts.path) Screen.Contacts else Screen.Home
    Column(Modifier.fillMaxSize()) {
        NavHost(
            modifier = Modifier.weight(1f).clipToBounds(),
            navController = controller,
            startDestination = Screen.Home.path,
            enterTransition = { slideIntoContainer(tabDirection(), tween(TRANSITION_MS)) },
            exitTransition = { slideOutOfContainer(tabDirection(), tween(TRANSITION_MS)) },
        ) {
            composable(Screen.Home.path) {
                HomeScreen(viewModel<HomeViewModel>(factory = factory))
            }
            composable(Screen.Contacts.path) {
                BackHandler(onBack = dropUnlessResumed { controller.selectTab(Screen.Home) })
                ContactListScreen(viewModel<ContactListViewModel>(factory = factory))
            }
        }
        MainNavigationBar(selected, onSelect = controller::selectTab)
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): SlideDirection {
    return if (targetState.destination.route == Screen.Contacts.path) SlideDirection.Start else SlideDirection.End
}

private fun NavHostController.selectTab(screen: Screen.Tab) {
    val current = currentDestination ?: return
    if (current.route == screen.path) return
    navigate(screen.path) {
        popUpTo(current.id) {
            inclusive = true
            saveState = true
        }
        restoreState = true
    }
}
