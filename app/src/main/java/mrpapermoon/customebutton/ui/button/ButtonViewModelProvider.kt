package mrpapermoon.customebutton.ui.button

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import mrpapermoon.customebutton.ui.share.ButtonSelection

private const val SELECTION_KEY = "button.selection"

/** Restore only an ID. A new process must verify access before displaying the invitation. */
@Composable
internal fun buttonViewModel(
    owner: NavBackStackEntry,
    factory: ButtonViewModel.Factory,
    buttonId: String? = null,
): ButtonViewModel {
    val registry = owner.savedStateRegistry
    val button = viewModel<ButtonViewModel>(viewModelStoreOwner = owner) {
        val restored = registry.consumeRestoredStateForKey(SELECTION_KEY)?.getString(SELECTION_KEY)
        val id = (buttonId ?: restored)?.takeIf(String::isNotBlank)
        factory.create(id?.let(ButtonSelection::Existing))
    }
    SideEffect {
        if (registry.getSavedStateProvider(SELECTION_KEY) == null) {
            registry.registerSavedStateProvider(SELECTION_KEY) {
                Bundle().apply { putString(SELECTION_KEY, button.selectedButtonId) }
            }
        }
    }
    return button
}
