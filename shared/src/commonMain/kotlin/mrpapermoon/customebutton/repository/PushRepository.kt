package mrpapermoon.customebutton.repository

interface PushRepository {
    suspend fun getToken(): String
    suspend fun deleteToken()
}
