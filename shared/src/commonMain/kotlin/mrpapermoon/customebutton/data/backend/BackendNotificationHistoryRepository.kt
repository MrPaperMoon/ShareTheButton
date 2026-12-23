package mrpapermoon.customebutton.data.backend

import dev.zacsweers.metro.Inject
import io.ktor.http.HttpMethod
import mrpapermoon.customebutton.entity.NotificationPage
import mrpapermoon.customebutton.repository.NotificationHistoryRepository

@Inject
class BackendNotificationHistoryRepository(private val api: BackendApiClient) : NotificationHistoryRepository {
    override suspend fun load(accountId: String, before: Long?): NotificationPage {
        val path = if (before == null) "me/notifications" else "me/notifications?before=$before"
        return api.call(accountId, HttpMethod.Get, path)
    }
}
