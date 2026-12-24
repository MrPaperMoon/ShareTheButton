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
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.ButtonReviewScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.share.ShareButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel

private const val BUTTON_FORM = "create/form"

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

    NavHost(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        navController = pages,
        startDestination = root.path,
        enterTransition = { slideInVertically(tween(TRANSITION_MS)) { it } },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { slideOutVertically(tween(TRANSITION_MS)) { it } },
    ) {
        composable(root.path) { entry ->
            pages.Destination(entry, tabs, tab, rootContent)
        }
        when (root) {
            Screen.Home -> {
                navigation(startDestination = BUTTON_FORM, route = Screen.Create.path) {
                    composable(BUTTON_FORM) { entry ->
                        pages.Destination(entry, tabs, tab) {
                            CreateButtonScreen(pages.creatorViewModel(entry, factory))
                        }
                    }
                    composable(Screen.Review.path) { entry ->
                        pages.Destination(entry, tabs, tab) {
                            ButtonReviewScreen(pages.creatorViewModel(entry, factory))
                        }
                    }
                }
                composable(
                    Screen.Share.route,
                    arguments = listOf(navArgument("buttonId") { type = NavType.StringType }),
                ) { entry ->
                    pages.Destination(entry, tabs, tab) {
                        ShareButtonScreen(viewModel<ShareButtonViewModel>(factory = factory))
                    }
                }
            }
            Screen.Contacts -> composable(Screen.ContactInvite.path) { entry ->
                pages.Destination(entry, tabs, tab) {
                    ShareContactScreen(viewModel<ContactInviteViewModel>(factory = factory))
                }
            }
            else -> error("Unknown tab: $root")
        }
    }
}

/** Only the top page of the active tab can issue navigation events during a transition. */
@Composable
private fun NavHostController.Destination(
    entry: NavBackStackEntry,
    tabs: NavHostController,
    tab: NavBackStackEntry,
    content: @Composable () -> Unit,
) {
    val dispatcher = remember(this, entry, tabs, tab) {
        NavigationDispatcher { event ->
            if (tabs.currentBackStackEntry === tab && currentBackStackEntry === entry) {
                dispatch(event, tabs)
            }
        }
    }
    CompositionLocalProvider(LocalNavigationEventHandler provides dispatcher, content = content)
}

@Composable
private fun NavHostController.creatorViewModel(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
): CreateButtonViewModel {
    val owner = remember(entry) { getBackStackEntry(Screen.Create.path) }
    return viewModel(viewModelStoreOwner = owner, factory = factory)
}

private fun NavHostController.dispatch(event: NavigationEvent, tabs: NavHostController) {
    when (event) {
        NavigationEvent.FinishGraph -> popBackStack(graph.id, inclusive = true)
        NavigationEvent.PopBackStack -> if (previousBackStackEntry != null) popBackStack()
        is NavigationEvent.ButtonCreated -> navigate(Screen.Share(event.buttonId).path) {
            popUpTo(Screen.Create.path) { inclusive = true }
        }
        is NavigationEvent.NavigateTo -> when (val screen = event.screen) {
            Screen.Home, Screen.Contacts -> tabs.selectTab(screen)
            else -> navigate(screen.path) { launchSingleTop = screen.singleInstance }
        }
    }
}
