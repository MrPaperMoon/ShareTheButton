package mrpapermoon.customebutton.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ButtonPressTest {
    private val payload = mapOf(
        "type" to "button_press",
        "pressId" to "30222333-1111-8234-8321-000000000001",
        "senderId" to "10222333-1111-4234-8321-000000000002",
        "senderName" to "Alice & Co",
        "recipientId" to "10222333-1111-4234-8321-000000000003",
        "buttonId" to "10222333-1111-4234-8321-000000000004",
        "title" to "Привет / 100%",
        "notificationText" to "Я уже дома! 💜",
        "color" to "-142",
    )

    @Test
    fun preservesValidPressesAndRejectsMalformedOrUnrelatedMessages() {
        val press = assertNotNull(ButtonPress.parse(payload + ("sentAt" to "1797000000123")))
        assertEquals(payload.getValue("recipientId"), press.recipientId)
        assertEquals(payload.getValue("senderId"), press.sender.userId)
        assertEquals(payload.getValue("senderName"), press.sender.name)
        assertEquals(payload.getValue("notificationText"), press.message)
        assertEquals(1_797_000_000_123L, press.sentAt)
        assertEquals(press, ButtonPress.decode(press.encode()))

        assertNotNull(ButtonPress.parse(payload))
        for (key in payload.keys) assertNull(ButtonPress.parse(payload - key), key)
        for ((key, value) in listOf(
            "type" to "invitation", "pressId" to "../", "senderId" to "a/b",
            "senderId" to payload.getValue("recipientId"), "buttonId" to "0", "recipientId" to "",
            "senderName" to "  ", "senderName" to "x".repeat(81), "title" to "a\nb",
            "notificationText" to " ", "notificationText" to "x".repeat(201), "color" to "2147483648",
            "sentAt" to "0", "sentAt" to "invalid",
        )) assertNull(ButtonPress.parse(payload + (key to value)), key)
        assertNull(ButtonPress.decode("{invalid"))
    }
}
