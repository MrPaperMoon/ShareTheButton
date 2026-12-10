package mrpapermoon.customebutton.ui.share

internal fun invitationLink(action: String, id: String, name: String): String =
    "customebutton://$action/${id.encodeUriComponent()}?name=${name.encodeUriComponent()}"

private fun String.encodeUriComponent(): String =
    encodeToByteArray().joinToString("") { byte ->
        val value = byte.toInt() and 0xff
        val char = value.toChar()
        if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char in "-._~") {
            char.toString()
        } else {
            "%" + value.toString(16).uppercase().padStart(2, '0')
        }
    }
