package mrpapermoon.customebutton.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigator

@Serializable
internal data object ContactsGraph : TabGraph

internal fun NavGraphBuilder.contactsGraph(
    controller: NavHostController,
    screens: TabScreens,
    listModifier: Modifier,
) {
    navigation<ContactsGraph>(startDestination = ContactsRoute.People) {
        composable<ContactsRoute.People> { entry ->
            val navigation = controller.navigator(entry)
            BackHandler { navigation.selectTab(STBBottomNavigationTab.Home) }
            screens.Contacts(navigation, listModifier.blockGesturesOnExit(navigation))
        }
        composable<ContactsRoute.Invite> { entry ->
            screens.InviteContact(controller.navigator(entry))
        }
    }
}
