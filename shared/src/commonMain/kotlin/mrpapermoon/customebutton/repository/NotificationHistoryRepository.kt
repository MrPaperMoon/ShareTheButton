package mrpapermoon.customebutton.repository

import mrpapermoon.customebutton.entity.NotificationPage

fun interface NotificationHistoryRepository {
    /** Returns the newest events for the signed-in account, strictly before [before] if provided. */
    suspend fun load(accountId: String, before: Long?): NotificationPage
}
