package mrpapermoon.customebutton.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import mrpapermoon.customebutton.ui.StateAccess

/** Connects the shared reducer to the backing flow observed by Compose. */
internal fun <S> MutableStateFlow<S>.asStateAccess(): StateAccess<S> =
    StateAccess(read = { value }, updateIf = ::updateIf)

/**
 * Rechecks [condition] on each atomic retry. Returning false tells the reducer that a
 * concurrent update made the request ineligible before any actor work was started.
 */
internal fun <S> MutableStateFlow<S>.updateIf(condition: (S) -> Boolean, transform: (S) -> S): Boolean {
    update { current ->
        if (!condition(current)) return false
        transform(current)
    }
    return true
}
