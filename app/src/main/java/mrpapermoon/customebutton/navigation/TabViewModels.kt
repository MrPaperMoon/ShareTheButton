package mrpapermoon.customebutton.navigation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.home.HomeViewModel

internal class TabViewModels(
    val home: HomeViewModel,
    val contacts: ContactListViewModel,
)

/** Use the signed-in store even for the tab that has no back stack entry yet. */
internal suspend fun ViewModelStoreOwner.preloadTabs(factory: ViewModelProvider.Factory) = coroutineScope {
    val provider = ViewModelProvider.create(this@preloadTabs, factory)
    val home = async { provider[HomeViewModel::class] }
    val contacts = async { provider[ContactListViewModel::class] }
    TabViewModels(home.await(), contacts.await())
}
