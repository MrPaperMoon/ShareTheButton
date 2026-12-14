package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.entity.SharedButton

/**
 * @property accepted Notifications accepted by the push provider.
 * @property failed Notifications rejected by the push provider.
 */
@Serializable
data class DeliveryReport(val accepted: Int, val failed: Int)

fun interface PressButton {
    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend operator fun invoke(id: String): DeliveryReport
}

interface ButtonRepository {
    /** Latest buttons belonging to the active account. */
    val buttons: Flow<List<SharedButton>>

    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend fun get(id: String): ButtonEntity?

    @Throws(RemoteDataException::class, IllegalStateException::class, ButtonAlreadyExistException::class)
    suspend fun add(button: ButtonEntity)

    @Throws(RemoteDataException::class, IllegalStateException::class)
    suspend fun load()

    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend fun join(buttonId: String, buttonName: String): SharedButton

    class ButtonAlreadyExistException(button: ButtonEntity) : Exception("Button $button already exists")
}
