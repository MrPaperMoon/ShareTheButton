package mrpapermoon.customebutton

internal const val TEST_RECIPIENT = "03ba106c-0ac1-4ab4-862c-d16c62d04008"

internal fun testPressData(
    index: Int = 1,
    name: String = "Alice",
    message: String = "Обнимаю тебя! 💜",
) = mapOf(
    "type" to "button_press",
    "pressId" to "31230bba-4988-48ad-9900-a57b28a1554$index",
    "senderId" to "8ab8fc62-79aa-4dbc-b6f8-82495984851$index",
    "senderName" to name,
    "recipientId" to TEST_RECIPIENT,
    "buttonId" to "3b80cad9-ad78-4879-bace-e868aa190fea",
    "title" to "Hug / 100%",
    "notificationText" to message,
    "color" to 0xFFF4A7C1.toInt().toString(),
)
