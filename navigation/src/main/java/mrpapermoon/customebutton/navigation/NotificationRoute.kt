package mrpapermoon.customebutton.navigation

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigator

private const val SNAPSHOT = "buttonPress"

@Serializable
internal data class NotificationRoute(val pressId: String)

/** Replace an open message while retaining the original tab, editor or invitation beneath it. */
internal fun NavHostController.openNotification(request: NotificationRequest) {
    val replace = currentDestination?.hasRoute<NotificationRoute>() == true
    navigate(NotificationRoute(request.pressId)) {
        if (replace) popUpTo<NotificationRoute> { inclusive = true }
    }
    checkNotNull(currentBackStackEntry).savedStateHandle[SNAPSHOT] = request.snapshot
}

internal fun NavGraphBuilder.notificationDestination(controller: NavHostController, screens: TabScreens) {
    composable<NotificationRoute> { entry ->
        val route = entry.toRoute<NotificationRoute>()
        screens.Notification(controller.navigator(entry), route.pressId, entry.savedStateHandle[SNAPSHOT])
    }
}
