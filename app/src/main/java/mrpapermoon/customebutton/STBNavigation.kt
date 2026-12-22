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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.MutableCreationExtras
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
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.profile.ProfileEditorDialog
import mrpapermoon.customebutton.ui.profile.ProfileLoading
import mrpapermoon.customebutton.ui.profile.ProfileScreen
import mrpapermoon.customebutton.ui.profile.ProfileViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeBackdrop
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.widget.MainNavigationBar

private const val MAIN_GRAPH = "buttons"
private const val HOME_GRAPH = "homeGraph"
private const val PEOPLE_GRAPH = "peopleGraph"
private const val PROFILE_GRAPH = "profileGraph"
private const val TRANSITION_MS = 300

@Composable
fun STBNavigation(
    accountId: String?,
    factory: ViewModelProvider.Factory,
) {
    if (accountId == null) {
        WelcomeScreen(viewModel<WelcomeViewModel>(factory = factory))
    } else {
        key(accountId) { RegisteredSession(accountId, factory) }
    }
}

@Composable
private fun RegisteredSession(accountId: String, factory: ViewModelProvider.Factory) {
    val profile = viewModel<ProfileViewModel>(
        key = "profile:$accountId",
        factory = factory,
        extras = remember(accountId) { MutableCreationExtras().apply { set(ProfileViewModel.AccountId, accountId) } },
    )
    val state by profile.viewState.collectAsStateWithLifecycle()
    when {
        state.profile == null -> ProfileLoading(state, profile)
        !state.ready -> {
            WelcomeBackdrop()
            ProfileEditorDialog(state, profile)
        }
        else -> MainNavigation(factory, profile)
    }
}

@Composable
private fun MainNavigation(factory: ViewModelProvider.Factory, profile: ProfileViewModel) {
    val navController = rememberNavController()
    val dispatcher = remember(navController) { NavigationDispatcher(navController::dispatch) }
    val entry by navController.currentBackStackEntryAsState()

    CompositionLocalProvider(LocalNavigationEventHandler provides dispatcher) {
        Scaffold(
            bottomBar = {
                val current = entry
                if (current != null) {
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
                        HomeScreen(viewModel<HomeViewModel>(factory = factory))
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
                navigation(startDestination = Screen.Profile.path, route = PROFILE_GRAPH) {
                    composable(Screen.Profile.path) {
                        BackHandler { dispatcher.onNavigationEvent(NavigationEvent.NavigateTo(Screen.Home)) }
                        ProfileScreen(profile)
                    }
                }
            }
        }
    }
}

private val NavBackStackEntry.tab: Screen
    get() = when (destination.parent?.route) {
        PEOPLE_GRAPH -> Screen.Contacts
        PROFILE_GRAPH -> Screen.Profile
        else -> Screen.Home
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.direction(): SlideDirection =
    when {
        initialState.tab == targetState.tab -> SlideDirection.Up
        targetState.tab == Screen.Profile || initialState.tab == Screen.Home -> SlideDirection.Start
        else -> SlideDirection.End
    }

private fun NavHostController.dispatch(event: NavigationEvent) {
    when (event) {
        NavigationEvent.FinishGraph -> popBackStack(MAIN_GRAPH, inclusive = true)
        NavigationEvent.PopBackStack -> popBackStack()
        is NavigationEvent.NavigateTo -> when (event.screen) {
            Screen.Home -> selectTab(HOME_GRAPH)
            Screen.Contacts -> selectTab(PEOPLE_GRAPH)
            Screen.Profile -> selectTab(PROFILE_GRAPH)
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
