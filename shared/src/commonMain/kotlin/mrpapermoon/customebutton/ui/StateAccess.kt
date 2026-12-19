package mrpapermoon.customebutton.ui

import mrpapermoon.customebutton.util.Provider

/**
 * Lets the reducer read and update the same snapshot that the platform UI observes.
 *
 * Android applies the condition and transformation inside MutableStateFlow.update.
 * A SwiftUI ViewModel could perform both synchronously on the main actor.
 *
 * @param read Returns the latest snapshot owned by the platform ViewModel.
 * @param updateIf Commits a transformation only when its condition holds for the snapshot
 *     being replaced. Returns false if the condition fails, including on a retry.
 *     The reducer can start work after a successful return without running I/O inside a retry.
 */
class StateAccess<S>(
    private val read: () -> S,
    internal val updateIf: (condition: (S) -> Boolean, transform: (S) -> S) -> Boolean,
) : Provider<S> {
    override fun invoke(): S = read()

    internal fun update(transform: (S) -> S) {
        updateIf({ true }, transform)
    }
}
