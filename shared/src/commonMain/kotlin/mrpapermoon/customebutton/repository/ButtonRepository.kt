package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.entity.SharedButton

/**
 * Provides access to buttons the user created or joined by invitation.
 *
 * Backend operations require a configured API and the same signed-in account throughout the request.
 * A missing configuration, missing session or account change raises [IllegalStateException].
 */
interface ButtonRepository {
    /** Latest available buttons, including those shared by other users. */
    val buttons: Flow<List<SharedButton>>

    /**
     * Looks up a button without joining it.
     *
     * @return The button with the given [id], or `null` if it is missing or inaccessible.
     * @throws IllegalArgumentException if the backend requires a UUID and [id] is invalid.
     * @throws RemoteDataException if the remote lookup fails.
     */
    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend fun get(id: String): SharedButton?

    /**
     * Saves [button] under its existing ID. Retry the same draft with the same ID after a failure.
     *
     * A local save can survive a failed publication. Repeating it republishes the button
     * without inserting a second row. The backend also allows the owner to update the button.
     *
     * @return The published button, including any changes made by the backend.
     * @throws ButtonAlreadyExistException if a local row with this ID differs or belongs to someone else.
     * @throws IllegalArgumentException if the backend requires a UUID and the button ID is invalid.
     * @throws RemoteDataException if publication fails, including a rejected write to someone else's button.
     */
    @Throws(
        RemoteDataException::class,
        IllegalStateException::class,
        IllegalArgumentException::class,
        ButtonAlreadyExistException::class,
    )
    suspend fun add(button: SharedButton): SharedButton

    /**
     * Refreshes [buttons] from the remote store.
     *
     * @throws RemoteDataException if synchronization fails.
     */
    @Throws(RemoteDataException::class, IllegalStateException::class)
    suspend fun load()

    /**
     * Adds the invited button to [buttons] after matching [buttonId] and [buttonName].
     *
     * @return The button described by the invitation.
     * @throws IllegalArgumentException if the invitation is invalid or no longer matches a button.
     * @throws RemoteDataException if the remote store cannot complete the operation.
     */
    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend fun join(buttonId: String, buttonName: String): SharedButton

    /** A conflicting local button prevented [add] from saving or publishing the draft. */
    class ButtonAlreadyExistException(button: SharedButton) : Exception("Button ${button.id} already exists")
}
