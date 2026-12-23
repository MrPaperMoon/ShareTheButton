package mrpapermoon.customebutton.domain

import kotlin.test.Test
import kotlin.test.assertNull

internal val testPressData = mapOf(
    "type" to "button_press",
    "pressId" to "30222333-1111-4234-8321-000000000001",
    "senderId" to "10222333-1111-4234-8321-000000000002",
    "senderName" to "Alice & Co",
    "recipientId" to "10222333-1111-4234-8321-000000000003",
    "buttonId" to "10222333-1111-4234-8321-000000000004",
    "title" to "Привет / 100%",
    "notificationText" to "Обнимаю тебя! 💜 ?#&",
    "color" to "-142",
)

class ButtonPressTest {
    @Test
    fun incompleteMalformedOrUnrelatedMessagesAreIgnored() {
        val payload = testPressData
        for (key in payload.keys) assertNull(ButtonPress.parse(payload - key), key)
        for ((key, value) in listOf(
            "type" to "invitation", "pressId" to "../", "senderId" to "a/b",
            "senderId" to payload.getValue("recipientId"), "buttonId" to "0", "recipientId" to "",
            "senderName" to "  ", "senderName" to "x".repeat(81), "title" to "a\nb",
            "notificationText" to " ", "notificationText" to "x".repeat(201), "color" to "2147483648",
        )) assertNull(ButtonPress.parse(payload + (key to value)), key)
        assertNull(ButtonPress.decode("{invalid"))
    }
}
