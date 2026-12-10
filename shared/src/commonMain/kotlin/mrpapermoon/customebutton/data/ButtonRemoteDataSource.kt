package mrpapermoon.customebutton.data

import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.entity.SharedButton

interface ButtonRemoteDataSource {
    suspend fun save(button: SharedButton)
    suspend fun fetch(buttonId: String): ButtonEntity?
    suspend fun addToMyButtons(buttonId: String)
    suspend fun myButtonIds(): List<String>
}
