package mrpapermoon.customebutton.navigation

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute

/** Display order controls the direction of horizontal transitions. */
enum class STBBottomNavigationTab(internal val graph: TabGraph?) {
    Home(HomeGraph),
    Contacts(ContactsGraph),
    Profile(null);

    /** A placeholder tab has no graph to open. */
    val enabled: Boolean get() = graph != null
}

/** The bar belongs to each tab's start destination. Deeper destinations fill the host. */
internal val NavDestination.bottomNavigationTab: STBBottomNavigationTab?
    get() {
        val graph = parent ?: return null
        if (id != graph.startDestinationId) return null

        return STBBottomNavigationTab.entries.firstOrNull { tab ->
            tab.graph != null && graph.hasRoute(tab.graph::class)
        }
    }
