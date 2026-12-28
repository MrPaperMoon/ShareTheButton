package mrpapermoon.customebutton.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.execute
import mrpapermoon.customebutton.navigation.utils.navigationViewModel

private const val TRANSITION_MS = 300

@Serializable
internal data object MainGraph

/**
 * Hosts both tab stacks. Only the root lists reserve space for [bottomBar].
 * An external [notification] can arrive before any screen has resumed. Acknowledge it with
 * [onNotificationHandled] once the destination owns the snapshot, leaving the tab stack intact.
 */
@Composable
fun MainTabs(
    screens: TabScreens,
    contentInsets: WindowInsets,
    notification: NotificationRequest?,
    onNotificationHandled: (String) -> Unit,
    bottomBar: @Composable (STBBottomNavigationTab, (STBBottomNavigationTab) -> Unit) -> Unit,
) {
    val controller = rememberNavController()
    val entry = controller.currentBackStackEntryAsState().value
    val transitioning = key(entry?.id) {
        entry?.lifecycle?.currentStateAsState()?.value == Lifecycle.State.STARTED
    }
    val tab = entry?.destination?.bottomNavigationTab ?: when {
        // Reserve the bar on the first measure, before NavHost reports its start entry.
        entry == null -> STBBottomNavigationTab.Home
        // A gesture can expose the previous list without committing the pop.
        transitioning -> controller.previousBackStackEntry?.destination?.bottomNavigationTab
        else -> null
    }
    val navigation = entry?.let { controller.navigationViewModel(it) }

    LaunchedEffect(controller, navigation) {
        navigation?.collectCommands(controller::execute)
    }
    LaunchedEffect(controller, notification) {
        if (notification != null) {
            controller.openNotification(notification)
            onNotificationHandled(notification.pressId)
        }
    }

    SharedTransitionLayout {
        Scaffold(
            contentWindowInsets = contentInsets,
            bottomBar = {
                if (tab != null) {
                    bottomBar(tab) { target ->
                        if (entry != null && target != tab) navigation?.selectTab(entry.id, target)
                    }
                }
            },
        ) { padding ->
            val listModifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)

            NavHost(
                navController = controller,
                route = MainGraph::class,
                startDestination = HomeGraph,
                modifier = Modifier
                    .fillMaxSize()
                    // During a vertical transition the moving page covers the stationary bar.
                    .renderInSharedTransitionScopeOverlay { transitioning && tab != null }
                    .clipToBounds(),
                enterTransition = { enterTab() ?: slideInVertically(tween(TRANSITION_MS)) { it } },
                exitTransition = { exitTab() ?: ExitTransition.KeepUntilTransitionsFinished },
                popEnterTransition = { enterTab() ?: EnterTransition.None },
                popExitTransition = { exitTab() ?: slideOutVertically(tween(TRANSITION_MS)) { it } },
            ) {
                homeGraph(controller, screens, listModifier)
                contactsGraph(controller, screens, listModifier)
                notificationDestination(controller, screens)
            }
        }
    }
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
