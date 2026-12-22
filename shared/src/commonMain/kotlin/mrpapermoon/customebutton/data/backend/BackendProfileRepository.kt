package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.Inject
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.entity.UserProfile
import mrpapermoon.customebutton.repository.ProfilePatch
import mrpapermoon.customebutton.repository.ProfileRepository

@Inject
class BackendProfileRepository(private val api: BackendApiClient) : ProfileRepository {
    override suspend fun load(accountId: String): UserProfile =
        api.call(accountId, HttpMethod.Get, "me/profile")

    override suspend fun update(accountId: String, patch: ProfilePatch): UserProfile =
        api.call(accountId, HttpMethod.Patch, "me/profile", Json.encodeToString(patch))
}
