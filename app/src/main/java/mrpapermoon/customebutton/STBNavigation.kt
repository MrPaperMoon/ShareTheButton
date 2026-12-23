package mrpapermoon.customebutton

import android.os.Bundle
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.get
import androidx.navigation.navArgument
import androidx.navigation.navOptions
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.notification.ButtonNotificationScreen
import mrpapermoon.customebutton.ui.notification.ButtonNotificationViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.widget.MainNavigationBar

private const val MAIN_GRAPH = "buttons"
private const val HOME_GRAPH = "homeGraph"
private const val PEOPLE_GRAPH = "peopleGraph"
private const val PRESS_ID = "pressId"
private const val PRESS_SNAPSHOT = "buttonPress"
private const val TRANSITION_MS = 300

/** Restore a back stack for its owner only. Switching accounts discards the old stack and saved tabs. */
@Composable
fun STBNavigation(
    account: RegisteredAccount?,
    factory: ViewModelProvider.Factory,
    pendingNavigation: NavigationEvent?,
    onNavigated: (NavigationEvent) -> Unit,
) {
    val stacks = rememberSaveableStateHolder()
    val owner = account?.userId.orEmpty()
    var previousOwner by rememberSaveable { mutableStateOf(owner) }
    if (previousOwner != owner) {
        SideEffect {
            stacks.removeState(previousOwner)
            previousOwner = owner
        }
    }

    stacks.SaveableStateProvider(owner) {
        AccountNavigation(account, factory, pendingNavigation, onNavigated)
    }
}

@Composable
private fun AccountNavigation(
    account: RegisteredAccount?,
    factory: ViewModelProvider.Factory,
    pendingNavigation: NavigationEvent?,
    onNavigated: (NavigationEvent) -> Unit,
) {
    val navController = rememberNavController()
    val dispatcher = remember(navController) { NavigationDispatcher(navController::dispatch) }
    val entry by navController.currentBackStackEntryAsState()

    // The host can accept commands only after installing its first destination.
    if (entry != null && pendingNavigation != null) {
        LaunchedEffect(dispatcher, pendingNavigation) {
            dispatcher.onNavigationEvent(pendingNavigation)
            onNavigated(pendingNavigation)
        }
    }

    CompositionLocalProvider(LocalNavigationEventHandler provides dispatcher) {
        NavigationContent(account, factory, navController, entry)
    }
}

@Composable
private fun NavigationContent(
    account: RegisteredAccount?,
    factory: ViewModelProvider.Factory,
    navController: NavHostController,
    entry: NavBackStackEntry?,
) {
    val dispatcher = LocalNavigationEventHandler.current
    val isLoggedIn = account != null
    val recipientId by rememberUpdatedState(account?.contactId)
    Scaffold(
        bottomBar = {
            if (isLoggedIn && entry != null) {
                AnimatedVisibility(
                    visible = entry.destination.id == entry.destination.parent?.startDestinationId,
                    enter = expandVertically(tween(TRANSITION_MS), expandFrom = Alignment.Top),
                    exit = shrinkVertically(tween(TRANSITION_MS), shrinkTowards = Alignment.Top),
                ) {
                    MainNavigationBar(selected = entry.tab) { tab ->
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
                Screen.ButtonNotification.route,
                arguments = listOf(navArgument(PRESS_ID) { type = NavType.StringType }),
            ) { notification ->
                ButtonNotificationDestination(notification, recipientId)
            }
        }
    }
}

@Composable
private fun ButtonNotificationDestination(entry: NavBackStackEntry, recipientId: String?) {
    val press = remember(entry, recipientId) {
        val arguments = entry.arguments ?: return@remember null
        val snapshot = arguments.getString(PRESS_SNAPSHOT)?.let(ButtonPress::decode)
        snapshot?.takeIf { it.id == arguments.getString(PRESS_ID) && it.recipientId == recipientId }
    }
    if (press == null) {
        val dispatcher = LocalNavigationEventHandler.current
        // An outgoing notification must never dismiss its replacement.
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            dispatcher.onNavigationEvent(NavigationEvent.PopBackStack)
        }
        return
    }

    ButtonNotificationScreen(viewModel { ButtonNotificationViewModel(press) })
}

private val NavBackStackEntry.tab: Screen
    get() = when {
        destination.parent?.route == PEOPLE_GRAPH -> Screen.Contacts
        destination.route == Screen.ButtonNotification.route -> Screen.Contacts
        else -> Screen.Home
    }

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
            else -> openScreen(event)
        }
    }
}

private fun NavHostController.openScreen(event: NavigationEvent.NavigateTo) {
    val screen = event.screen
    val current = currentDestination
    val replaceNotification = screen is Screen.ButtonNotification && current?.route == Screen.ButtonNotification.route
    val options = navOptions {
        if (current != null && (event.replaceCurrent || replaceNotification)) {
            popUpTo(current.id) { inclusive = true }
        }
        launchSingleTop = screen.singleInstance
    }

    if (screen is Screen.ButtonNotification) {
        // Arguments are saved with the entry without exposing the private text in a URI.
        val arguments = Bundle().apply {
            putString(PRESS_ID, screen.press.id)
            putString(PRESS_SNAPSHOT, screen.press.encode())
        }
        navigate(graph[Screen.ButtonNotification.route].id, arguments, options)
    } else {
        navigate(screen.path, options)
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
