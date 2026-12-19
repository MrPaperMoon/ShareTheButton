package mrpapermoon.customebutton.ui

import kotlinx.coroutines.flow.Flow

/**
 * Supplies one cold result stream for each request accepted by a screen reducer.
 *
 * The native ViewModel owns the scope that collects this stream. Put work inside the
 * flow so cancelling the screen also cancels outstanding requests and subscriptions.
 */
fun interface Actor {
    /** Emits zero or more results for [event] in the order they become available. */
    fun act(event: Event): Flow<InternalEvent>
}
