package mrpapermoon.customebutton

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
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
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel

private const val MAIN_GRAPH = "buttons"
private const val TABS = "tabs"
private const val BUTTON_FORM = "create/form"
internal const val TRANSITION_MS = 300

/** Keeps the tab bar inside the page revealed by Back, so it never resizes an outgoing screen. */
@Composable
fun STBNavigation(
    isLoggedIn: Boolean,
    factory: ViewModelProvider.Factory,
) = key(isLoggedIn) {
    val host = rememberNavController()
    val tabs = rememberNavController()
    Scaffold { padding ->
        NavHost(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize()
                .clipToBounds(),
            navController = host,
            startDestination = TABS,
            route = MAIN_GRAPH,
            enterTransition = { slideInVertically(tween(TRANSITION_MS)) { it } },
            exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideOutVertically(tween(TRANSITION_MS)) { it } },
        ) {
            composable(TABS) { entry ->
                host.Destination(entry, tabs) {
                    if (isLoggedIn) {
                        MainTabs(tabs, factory)
                    } else {
                        WelcomeScreen(viewModel<WelcomeViewModel>(factory = factory))
                    }
                }
            }
            navigation(startDestination = BUTTON_FORM, route = Screen.Create.path) {
                composable(BUTTON_FORM) { entry ->
                    host.Destination(entry, tabs) {
                        CreateButtonScreen(host.creatorViewModel(entry, factory))
                    }
                }
                composable(Screen.Review.path) { entry ->
                    host.Destination(entry, tabs) {
                        ButtonReviewScreen(host.creatorViewModel(entry, factory))
                    }
                }
            }
            composable(
                Screen.Share.route,
                arguments = listOf(navArgument("buttonId") { type = NavType.StringType }),
            ) { entry ->
                host.Destination(entry, tabs) {
                    ShareButtonScreen(viewModel<ShareButtonViewModel>(factory = factory))
                }
            }
            composable(Screen.ContactInvite.path) { entry ->
                host.Destination(entry, tabs) {
                    ShareContactScreen(viewModel<ContactInviteViewModel>(factory = factory))
                }
            }
        }
    }
}

@Composable
private fun NavHostController.creatorViewModel(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
): CreateButtonViewModel {
    val owner = remember(entry) { getBackStackEntry(Screen.Create.path) }
    return viewModel(viewModelStoreOwner = owner, factory = factory)
}

@Composable
private fun NavHostController.Destination(
    entry: NavBackStackEntry,
    tabs: NavHostController,
    content: @Composable () -> Unit,
) {
    val dispatcher = remember(this, entry, tabs) {
        NavigationDispatcher { event ->
            // The outgoing page is still composed during the transition.
            if (currentBackStackEntry === entry) dispatch(event, tabs)
        }
    }
    CompositionLocalProvider(LocalNavigationEventHandler provides dispatcher, content = content)
}

private fun NavHostController.dispatch(event: NavigationEvent, tabs: NavHostController) {
    when (event) {
        NavigationEvent.FinishGraph -> popBackStack(MAIN_GRAPH, inclusive = true)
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
