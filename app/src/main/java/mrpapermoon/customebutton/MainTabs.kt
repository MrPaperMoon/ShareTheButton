package mrpapermoon.customebutton

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.widget.MainNavigationBar

internal const val TRANSITION_MS = 300

/** Each tab entry owns its child controller, saved state and screen ViewModels. */
@Composable
internal fun MainTabs(
    isLoggedIn: Boolean,
    factory: ViewModelProvider.Factory,
    modifier: Modifier = Modifier,
) {
    val tabs = rememberNavController()

    NavHost(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        navController = tabs,
        startDestination = Screen.Home.path,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
    ) {
        if (isLoggedIn) {
            tab(Screen.Home, tabs, factory) {
                HomeScreen(viewModel<HomeViewModel>(factory = factory))
            }
            tab(Screen.Contacts, tabs, factory) {
                BackHandler(onBack = dropUnlessResumed { tabs.selectTab(Screen.Home) })
                ContactListScreen(viewModel<ContactListViewModel>(factory = factory))
            }
        } else {
            composable(Screen.Home.path) {
                WelcomeScreen(viewModel<WelcomeViewModel>(factory = factory))
            }
        }
    }
}

private fun NavGraphBuilder.tab(
    screen: Screen,
    tabs: NavHostController,
    factory: ViewModelProvider.Factory,
    content: @Composable () -> Unit,
) {
    composable(screen.path) { entry ->
        TabNavHost(tabs, entry, screen, factory) {
            TabRoot(screen, content)
        }
    }
}

/** Only the list slides between tabs. The bar is revealed together with the list on Back. */
@Composable
private fun AnimatedContentScope.TabRoot(
    tab: Screen,
    content: @Composable () -> Unit,
) {
    val navigation = LocalNavigationEventHandler.current
    val direction = when (LocalLayoutDirection.current) {
        LayoutDirection.Ltr -> if (tab == Screen.Home) -1 else 1
        LayoutDirection.Rtl -> if (tab == Screen.Home) 1 else -1
    }
    val offset = remember(direction) {
        { width: Int -> direction * width }
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .animateEnterExit(
                    enter = slideInHorizontally(tween(TRANSITION_MS), offset),
                    exit = slideOutHorizontally(tween(TRANSITION_MS), offset),
                ),
        ) {
            content()
        }
        MainNavigationBar(tab) { target ->
            navigation.onNavigationEvent(NavigationEvent.NavigateTo(target))
        }
    }
}

internal fun NavHostController.selectTab(screen: Screen) {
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
