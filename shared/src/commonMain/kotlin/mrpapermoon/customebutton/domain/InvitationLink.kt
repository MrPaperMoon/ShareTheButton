package mrpapermoon.customebutton.domain

import io.ktor.http.URLDecodeException
import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter
import kotlin.uuid.Uuid

sealed interface InvitationLink {
    data class Join(val buttonId: String, val name: String) : InvitationLink
    data class Connect(val userId: String, val name: String) : InvitationLink
    enum class Invalid : InvitationLink { Button, Contact }
}

internal object InvitationLinks {
    private const val PREFIX = "customebutton://"
    private const val JOIN = "join"
    private const val CONNECT = "connect"
    private const val NAME = "name"

    fun join(buttonId: String, name: String): String = build(JOIN, buttonId, name)

    fun connect(userId: String, name: String): String = build(CONNECT, userId, name)

    private fun build(action: String, id: String, name: String): String =
        "$PREFIX$action/${id.encodeURLParameter()}?$NAME=${name.encodeURLParameter()}"

    /** Unrelated links are ignored. A malformed invitation retains its kind for feedback. */
    fun parse(link: String): InvitationLink? {
        if (!link.startsWith(PREFIX)) return null
        val target = link.removePrefix(PREFIX).substringBefore('#')
        val route = target.substringBefore('?')
        val invalid = when (route.substringBefore('/')) {
            JOIN -> InvitationLink.Invalid.Button
            CONNECT -> InvitationLink.Invalid.Contact
            else -> return null
        }

        return try {
            val id = route.substringAfter('/', "").trim('/').decodeURLPart()
            if (id.isBlank() || '/' in id || id == "." || id == "..") return invalid
            val name = target.substringAfter('?', "")
                .splitToSequence('&')
                .singleOrNull { it.substringBefore('=').decodeURLPart() == NAME }
                ?.substringAfter('=', "")
                ?.decodeURLPart()
            if (name.isNullOrBlank()) return invalid

            when (invalid) {
                InvitationLink.Invalid.Contact -> InvitationLink.Connect(id, name)
                InvitationLink.Invalid.Button -> {
                    if (Uuid.parseOrNull(id)?.toString() != id) return invalid
                    InvitationLink.Join(id, name)
                }
            }
        } catch (_: URLDecodeException) {
            invalid
        }
    }
}
