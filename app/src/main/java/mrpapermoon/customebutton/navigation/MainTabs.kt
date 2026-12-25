package mrpapermoon.customebutton.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.execute
import mrpapermoon.customebutton.navigation.utils.navigationViewModel
import mrpapermoon.customebutton.widget.STBBottomNavigationBar

private const val TRANSITION_MS = 300

@Serializable
internal data object MainGraph

@Composable
internal fun MainTabs(factory: ViewModelProvider.Factory, tabs: TabViewModels) {
    val controller = rememberNavController()
    val entry = controller.currentBackStackEntryAsState().value
    val tab = entry?.destination?.bottomNavigationTab ?: controller.previousBackStackEntry?.visibleTab()
    val navigation = entry?.let { controller.navigationViewModel(it) }

    LaunchedEffect(controller, navigation, factory) {
        navigation?.collectCommands { controller.execute(it, factory) }
    }

    ScaffoldWithBottomNavigation(
        bottomBar = { modifier ->
            if (tab != null && navigation != null) {
                STBBottomNavigationBar(
                    selected = tab,
                    onSelect = { navigation.selectTab(entry.id, it) },
                    modifier = modifier,
                )
            }
        },
    ) { listModifier ->
        NavHost(
            navController = controller,
            route = MainGraph::class,
            startDestination = HomeGraph,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { enterTab() ?: slideInVertically(tween(TRANSITION_MS)) { it } },
            exitTransition = { exitTab() ?: ExitTransition.KeepUntilTransitionsFinished },
            popEnterTransition = { enterTab() ?: EnterTransition.None },
            popExitTransition = { exitTab() ?: slideOutVertically(tween(TRANSITION_MS)) { it } },
        ) {
            homeGraph(controller, factory, tabs.home, listModifier)
            contactsGraph(controller, factory, tabs.contacts, listModifier)
        }
    }
}

// Predictive back starts the previous list before it becomes the current destination.
@Composable
private fun NavBackStackEntry.visibleTab(): STBBottomNavigationTab? {
    val state by lifecycle.currentStateAsState()
    return destination.bottomNavigationTab?.takeIf { state.isAtLeast(Lifecycle.State.STARTED) }
}

// Returning to the start tab can pop the stack instead of pushing a destination.
private fun AnimatedContentTransitionScope<NavBackStackEntry>.enterTab(): EnterTransition? =
    tabDirection?.let { slideIntoContainer(it, tween(TRANSITION_MS)) }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exitTab(): ExitTransition? =
    tabDirection?.let { slideOutOfContainer(it, tween(TRANSITION_MS)) }

private val AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection: SlideDirection?
    get() {
        val source = initialState.destination.bottomNavigationTab ?: return null
        val target = targetState.destination.bottomNavigationTab ?: return null
        return if (target > source) SlideDirection.Left else SlideDirection.Right
    }

/** Draw the bar behind the host. Only lists reserve its height, so a page can slide over both. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScaffoldWithBottomNavigation(
    bottomBar: @Composable (Modifier) -> Unit,
    content: @Composable (listModifier: Modifier) -> Unit,
) {
    // The list can restore its last row before the host reports the active destination.
    val density = LocalDensity.current
    val barInsets = rememberSaveable(
        saver = Saver<MutableWindowInsets, Float>(
            save = { with(density) { it.getBottom(this).toDp().value } },
            restore = { MutableWindowInsets(WindowInsets(bottom = it.dp)) },
        ),
    ) { MutableWindowInsets() }

    Scaffold { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .clipToBounds(),
        ) {
            bottomBar(
                Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { barInsets.insets = WindowInsets(bottom = it.height) },
            )
            content(Modifier.padding(barInsets.asPaddingValues()))
        }
    }
}
