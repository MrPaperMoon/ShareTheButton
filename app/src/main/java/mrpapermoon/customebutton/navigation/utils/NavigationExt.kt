package mrpapermoon.customebutton.navigation.utils

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import mrpapermoon.customebutton.navigation.STBBottomNavigationTab
import mrpapermoon.customebutton.navigation.bottomNavigationTab

internal fun NavHostController.selectTab(tab: STBBottomNavigationTab) {
    val target = tab.graph ?: return
    val entry = currentBackStackEntry ?: return
    val current = entry.destination.bottomNavigationTab ?: return
    if (tab == current || entry.lifecycle.currentState != Lifecycle.State.RESUMED) return

    navigate(target) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
