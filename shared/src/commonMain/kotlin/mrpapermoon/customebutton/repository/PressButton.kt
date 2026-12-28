package mrpapermoon.customebutton.repository

import mrpapermoon.customebutton.data.RemoteDataException

/** Sends a button press to eligible devices selected by the backend. */
fun interface PressButton {
    /**
     * Requests one press of the button identified by [id]. Each call is a separate press.
     *
     * @return Provider results per device, with both counts zero when there are no eligible devices.
     * @throws IllegalArgumentException if [id] is not a canonical UUID.
     * @throws IllegalStateException if the account is unavailable, changes or the backend is not configured.
     * @throws RemoteDataException if the backend rejects the press or the request fails.
     */
    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend operator fun invoke(id: String): DeliveryReport
}
