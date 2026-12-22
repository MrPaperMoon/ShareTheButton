package mrpapermoon.customebutton.repository

import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.entity.UserProfile

/** Missing fields are unchanged. Only an explicit skip finishes setup without submitting the form. */
@Serializable
data class ProfilePatch(
    val name: String? = null,
    val status: String? = null,
    val avatar: Avatar? = null,
    val skip: Boolean = false,
)

interface ProfileRepository {
    suspend fun load(accountId: String): UserProfile
    suspend fun update(accountId: String, patch: ProfilePatch): UserProfile
}
