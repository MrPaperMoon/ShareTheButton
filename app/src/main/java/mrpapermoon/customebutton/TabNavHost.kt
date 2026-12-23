package mrpapermoon.customebutton

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.share.ShareButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel

/** The root fills the same bounds as a page, including the space occupied by its bar. */
@Composable
internal fun TabNavHost(
    tabs: NavHostController,
    tab: NavBackStackEntry,
    root: Screen,
    factory: ViewModelProvider.Factory,
    rootContent: @Composable () -> Unit,
) {
    val pages = rememberNavController()

    @Composable
    fun Destination(entry: NavBackStackEntry, content: @Composable () -> Unit) {
        val dispatcher = remember(entry) {
            NavigationDispatcher { event ->
                // Both the old tab and its outgoing page can still be composed.
                if (tabs.currentBackStackEntry === tab && pages.currentBackStackEntry === entry) {
                    pages.dispatch(event, tabs)
                }
            }
        }
        CompositionLocalProvider(LocalNavigationEventHandler provides dispatcher, content = content)
    }

    NavHost(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        navController = pages,
        startDestination = root.path,
        enterTransition = { slideInVertically(tween(TRANSITION_MS)) { it } },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { slideOutVertically(tween(TRANSITION_MS)) { it } },
    ) {
        composable(root.path) { entry -> Destination(entry, rootContent) }
        when (root) {
            Screen.Home -> {
                composable(Screen.Create.path) { entry ->
                    Destination(entry) {
                        CreateButtonScreen(viewModel<CreateButtonViewModel>(factory = factory))
                    }
                }
                composable(
                    Screen.Share.route,
                    arguments = listOf(navArgument("buttonId") { type = NavType.StringType }),
                ) { entry ->
                    Destination(entry) {
                        ShareButtonScreen(viewModel<ShareButtonViewModel>(factory = factory))
                    }
                }
            }
            Screen.Contacts -> composable(Screen.ContactInvite.path) { entry ->
                Destination(entry) {
                    ShareContactScreen(viewModel<ContactInviteViewModel>(factory = factory))
                }
            }
            else -> error("Unknown tab: $root")
        }
    }
}

private fun NavHostController.dispatch(event: NavigationEvent, tabs: NavHostController) {
    when (event) {
        NavigationEvent.FinishGraph -> popBackStack(graph.id, inclusive = true)
        NavigationEvent.PopBackStack -> if (previousBackStackEntry != null) popBackStack()
        is NavigationEvent.NavigateTo -> when (val screen = event.screen) {
            Screen.Home, Screen.Contacts -> tabs.selectTab(screen)
            else -> navigate(screen.path) {
                if (event.replaceCurrent && previousBackStackEntry != null) {
                    currentDestination?.let { popUpTo(it.id) { inclusive = true } }
                }
                launchSingleTop = screen.singleInstance
            }
        }
    }
}
