package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow

/** A person's account ID and display name. */
data class Contact(val userId: String, val name: String)

interface ContactRepository {
    /** Observes the signed-in user's list. */
    fun contacts(): Flow<List<Contact>>

    /** Returns the current user's profile, creating it on first use. */
    suspend fun myContact(): Contact

    /** Adds the invited person and the current user to each other's lists. */
    suspend fun connect(person: Contact)
}
