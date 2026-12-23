package mrpapermoon.customebutton.repository

/**
 * @property userId The identity provider's private user ID, used for authenticated requests.
 * @property contactId Public backend ID used for invitations and push delivery. Older sessions
 * have only the provider ID until the next successful token sync.
 */
data class RegisteredAccount(val userId: String, val contactId: String? = null)
