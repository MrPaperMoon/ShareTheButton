package mrpapermoon.customebutton.repository

/**
 * @property userId The identity provider's private user ID, used for authenticated requests.
 * @property contactId Public backend ID used for invitations and matching notification recipients.
 */
data class RegisteredAccount(val userId: String, val contactId: String)
