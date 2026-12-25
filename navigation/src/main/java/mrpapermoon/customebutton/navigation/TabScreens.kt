package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry

/** App-provided destinations. Each navigator belongs to the calling entry. */
interface TabScreens {
    /** Home tab content with the scaffold's insets. */
    @Composable
    fun Buttons(navigation: Navigator, modifier: Modifier)

    /** The editor and its invitation share [owner] for the lifetime of the button graph. */
    @Composable
    fun CreateButton(navigation: Navigator, owner: NavBackStackEntry)

    /** The invitation can be entered directly or replace the editor. */
    @Composable
    fun ShareButton(navigation: Navigator, owner: NavBackStackEntry, route: ButtonRoute.Share)

    /** Contacts tab content with the scaffold's insets. */
    @Composable
    fun Contacts(navigation: Navigator, modifier: Modifier)

    /** The contact invitation belongs to the contacts tab. */
    @Composable
    fun InviteContact(navigation: Navigator)
}
