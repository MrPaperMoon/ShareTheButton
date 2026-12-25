package mrpapermoon.customebutton.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.home.HomeViewModel

/** Each tab can await its own model while the other one is still starting. */
internal class TabViewModels(
    owner: ViewModelStoreOwner,
    factory: ViewModelProvider.Factory,
    scope: CoroutineScope,
) {
    private val provider = ViewModelProvider.create(owner, factory)

    val home: Deferred<HomeViewModel> = scope.async(start = CoroutineStart.LAZY) {
        provider[HomeViewModel::class]
    }
    val contacts: Deferred<ContactListViewModel> = scope.async(start = CoroutineStart.LAZY) {
        provider[ContactListViewModel::class]
    }

    /** Start both jobs after composition commits, including the tab without a back stack entry. */
    fun preload() {
        home.start()
        contacts.start()
    }
}
