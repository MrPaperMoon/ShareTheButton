package mrpapermoon.customebutton.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import mrpapermoon.customebutton.R

internal sealed interface TabGraph

internal enum class STBBottomNavigationTab(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val graph: TabGraph?,
) {
    Home(R.drawable.home_24, R.string.nav_home, HomeGraph),
    Contacts(R.drawable.contacts_24, R.string.nav_people, ContactsGraph),
    Profile(R.drawable.profile_24, R.string.nav_profile, null),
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
