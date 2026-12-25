package mrpapermoon.customebutton.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel

/** Sign-in and the tab host each release their ViewModels when the session changes. */
@Composable
internal fun STBNavigation(
    isLoggedIn: Boolean,
    factory: ViewModelProvider.Factory,
) {
    if (!isLoggedIn) {
        val owner = rememberViewModelStoreOwner()
        WelcomeScreen(viewModel<WelcomeViewModel>(viewModelStoreOwner = owner, factory = factory))
        return
    }

    val owner = rememberViewModelStoreOwner()
    val tabs by produceState<TabViewModels?>(null, owner, factory) {
        value = owner.preloadTabs(factory)
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        tabs?.let { MainTabs(factory, it) }
    }
}
