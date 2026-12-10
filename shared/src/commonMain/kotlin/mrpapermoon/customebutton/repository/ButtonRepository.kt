package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.entity.SharedButton

interface ButtonRepository {
    val buttons: Flow<List<SharedButton>>
    suspend fun get(id: String): ButtonEntity?
    suspend fun add(button: ButtonEntity)
    suspend fun load()
    suspend fun join(buttonId: String, buttonName: String): SharedButton

    class ButtonAlreadyExistException(button: ButtonEntity) : Exception("Button $button already exists")
}
