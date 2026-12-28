package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelStoreOwner

/** App-provided destinations. Each navigator belongs to the calling entry. */
interface TabScreens {
    /** Home tab content with the scaffold's insets. */
    @Composable
    fun Buttons(navigation: Navigator, modifier: Modifier)

    /** Start a draft owned by the form entry. */
    @Composable
    fun CreateButton(navigation: Navigator)

    /** Review the [editor] draft and prepare the saved button's invitation in [buttonGraph]. */
    @Composable
    fun ReviewButton(navigation: Navigator, editor: ViewModelStoreOwner, buttonGraph: ViewModelStoreOwner)

    /** Open [route] in this visit to the button graph, identified by [owner]. */
    @Composable
    fun ShareButton(navigation: Navigator, owner: ViewModelStoreOwner, route: ButtonRoute.Share)

    /** Contacts tab content with the scaffold's insets. */
    @Composable
    fun Contacts(navigation: Navigator, modifier: Modifier)

    /** The contact invitation belongs to the contacts tab. */
    @Composable
    fun InviteContact(navigation: Navigator)

    /** Verify [snapshot] against [pressId] and the active account before displaying it. */
    @Composable
    fun Notification(navigation: Navigator, pressId: String, snapshot: String?)
}
