package mrpapermoon.customebutton.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlin.math.sign
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.execute
import mrpapermoon.customebutton.navigation.utils.navigationViewModel

private const val TRANSITION_MS = 300
private const val TAB_FADE_OUT_MS = 105

@Serializable
internal data object MainGraph

/**
 * Hosts both tab stacks. Only the root lists reserve space for [bottomBar].
 * The outgoing list stops handling gestures when the switch starts. Once it fades out,
 * the incoming list can scroll while it finishes appearing.
 */
@Composable
fun MainTabs(
    screens: TabScreens,
    contentInsets: WindowInsets,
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
    val tabShiftPx = with(LocalDensity.current) { 24.dp.roundToPx() }

    LaunchedEffect(controller, navigation) {
        navigation?.collectCommands(controller::execute)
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
                enterTransition = { enterTab(tabShiftPx) ?: slideInVertically(tween(TRANSITION_MS)) { it } },
                exitTransition = { exitTab() ?: ExitTransition.KeepUntilTransitionsFinished },
                popEnterTransition = { enterTab(tabShiftPx) ?: EnterTransition.None },
                popExitTransition = { exitTab() ?: slideOutVertically(tween(TRANSITION_MS)) { it } },
            ) {
                homeGraph(controller, screens, listModifier)
                contactsGraph(controller, screens, listModifier)
            }
        }
    }
}

/** Check each event so a drag that began before the exit frame cannot scroll the departing tab. */
internal fun Modifier.blockGesturesOnExit(navigation: Navigator): Modifier =
    pointerInput(navigation) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (!navigation.isCurrent) {
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }

// Returning to the start tab can pop the stack instead of pushing a destination.
private fun AnimatedContentTransitionScope<NavBackStackEntry>.enterTab(shiftPx: Int): EnterTransition? {
    val direction = tabDirection ?: return null
    val slide = slideIntoContainer(direction, tween(TRANSITION_MS)) { it.sign * shiftPx }
    // Let the outgoing labels disappear before the next list fades in.
    val fade = tween<Float>(
        durationMillis = TRANSITION_MS - TAB_FADE_OUT_MS,
        delayMillis = TAB_FADE_OUT_MS,
        easing = LinearOutSlowInEasing,
    )
    return slide + fadeIn(fade)
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exitTab(): ExitTransition? {
    val direction = tabDirection ?: return null
    // On pop the outgoing tab stays on top. Move it offscreen as soon as the fade ends.
    val exit = slideOutOfContainer(direction, snap(delayMillis = TAB_FADE_OUT_MS))
    return exit + fadeOut(tween(TAB_FADE_OUT_MS, easing = FastOutLinearInEasing))
}

private val AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection: SlideDirection?
    get() {
        val source = initialState.destination.bottomNavigationTab ?: return null
        val target = targetState.destination.bottomNavigationTab ?: return null
        return if (target > source) SlideDirection.Start else SlideDirection.End
    }
