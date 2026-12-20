package mrpapermoon.customebutton

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.ui.contacts.ButtonSenderScreen
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.share.ShareButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.widget.MainNavigationBar

private const val MAIN_GRAPH = "buttons"
private const val HOME_GRAPH = "homeGraph"
private const val PEOPLE_GRAPH = "peopleGraph"
private const val PRESS_STATE = "buttonPress"
private const val TRANSITION_MS = 300

@Composable
fun STBNavigation(
    account: RegisteredAccount?,
    factory: ViewModelProvider.Factory,
    pendingPress: ButtonPress?,
    onSenderShown: (String) -> Unit,
) = key(account?.userId) {
    val isLoggedIn = account != null
    val navController = rememberNavController()
    val dispatcher = remember(navController) { NavigationDispatcher(navController::dispatch) }
    val entry by navController.currentBackStackEntryAsState()

    // Scaffold composes its NavHost during layout. A cold tap must wait for the first entry.
    if (entry != null && pendingPress != null && account?.contactId == pendingPress.recipientId) {
        LaunchedEffect(pendingPress.id) {
            val replaceSender = navController.currentDestination?.route == Screen.Sender.route
            val sender = Screen.Sender(pendingPress.sender.userId)
            dispatcher.onNavigationEvent(NavigationEvent.NavigateTo(sender, replaceCurrent = replaceSender))
            // Keep private text out of the route. The entry restores it after process recreation.
            checkNotNull(navController.currentBackStackEntry).savedStateHandle[PRESS_STATE] = pendingPress.encode()
            onSenderShown(pendingPress.id)
        }
    }

    CompositionLocalProvider(LocalNavigationEventHandler provides dispatcher) {
        Scaffold(
            bottomBar = {
                val current = entry
                if (isLoggedIn && current != null) {
                    AnimatedVisibility(
                        visible = current.destination.id == current.destination.parent?.startDestinationId,
                        enter = expandVertically(tween(TRANSITION_MS), expandFrom = Alignment.Top),
                        exit = shrinkVertically(tween(TRANSITION_MS), shrinkTowards = Alignment.Top),
                    ) {
                        MainNavigationBar(selected = current.tab) { tab ->
                            dispatcher.onNavigationEvent(NavigationEvent.NavigateTo(tab))
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                modifier = Modifier
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .navigationBarsPadding()
                    .clipToBounds(),
                navController = navController,
                startDestination = HOME_GRAPH,
                route = MAIN_GRAPH,
                enterTransition = { slideIntoContainer(direction(), tween(TRANSITION_MS)) },
                exitTransition = { slideOutOfContainer(direction(), tween(TRANSITION_MS)) },
                popEnterTransition = { slideIntoContainer(SlideDirection.Down, tween(TRANSITION_MS)) },
                popExitTransition = { slideOutOfContainer(SlideDirection.Down, tween(TRANSITION_MS)) },
            ) {
                navigation(startDestination = Screen.Home.path, route = HOME_GRAPH) {
                    composable(Screen.Home.path) {
                        if (isLoggedIn) {
                            HomeScreen(viewModel<HomeViewModel>(factory = factory))
                        } else {
                            WelcomeScreen(viewModel<WelcomeViewModel>(factory = factory))
                        }
                    }
                    composable(Screen.Create.path) {
                        CreateButtonScreen(viewModel<CreateButtonViewModel>(factory = factory))
                    }
                    composable(
                        Screen.Share.route,
                        arguments = listOf(navArgument("buttonId") { type = NavType.StringType }),
                    ) {
                        ShareButtonScreen(viewModel<ShareButtonViewModel>(factory = factory))
                    }
                }
                navigation(startDestination = Screen.Contacts.path, route = PEOPLE_GRAPH) {
                    composable(Screen.Contacts.path) {
                        BackHandler { dispatcher.onNavigationEvent(NavigationEvent.NavigateTo(Screen.Home)) }
                        ContactListScreen(viewModel<ContactListViewModel>(factory = factory))
                    }
                    composable(Screen.ContactInvite.path) {
                        ShareContactScreen(viewModel<ContactInviteViewModel>(factory = factory))
                    }
                }
                composable(
                    Screen.Sender.route,
                    arguments = listOf(navArgument("senderId") { type = NavType.StringType }),
                ) { sender ->
                    val press = remember(sender) {
                        sender.savedStateHandle.get<String>(PRESS_STATE)?.let(ButtonPress::decode)
                    }
                    if (press == null || press.recipientId != account?.contactId ||
                        press.sender.userId != sender.arguments?.getString("senderId")
                    ) {
                        LaunchedEffect(sender) { navController.popBackStack() }
                    } else {
                        ButtonSenderScreen(press)
                    }
                }
            }
        }
    }
}

private val NavBackStackEntry.tab: Screen
    get() = if (destination.parent?.route == PEOPLE_GRAPH || destination.route == Screen.Sender.route) {
        Screen.Contacts
    } else Screen.Home

private fun AnimatedContentTransitionScope<NavBackStackEntry>.direction(): SlideDirection =
    when {
        initialState.tab == targetState.tab -> SlideDirection.Up
        targetState.tab == Screen.Contacts -> SlideDirection.Start
        else -> SlideDirection.End
    }

private fun NavHostController.dispatch(event: NavigationEvent) {
    when (event) {
        NavigationEvent.FinishGraph -> popBackStack(MAIN_GRAPH, inclusive = true)
        NavigationEvent.PopBackStack -> popBackStack()
        is NavigationEvent.NavigateTo -> when (event.screen) {
            Screen.Home -> selectTab(HOME_GRAPH)
            Screen.Contacts -> selectTab(PEOPLE_GRAPH)
            else -> navigate(event.screen.path) {
                if (event.replaceCurrent) {
                    currentDestination?.let { popUpTo(it.id) { inclusive = true } }
                }
                launchSingleTop = event.screen.singleInstance
            }
        }
    }
}

private fun NavHostController.selectTab(route: String) {
    val current = currentDestination?.parent ?: return
    if (current.route == route) return
    navigate(route) {
        popUpTo(current.id) {
            inclusive = true
            saveState = true
        }
        restoreState = true
    }
}
