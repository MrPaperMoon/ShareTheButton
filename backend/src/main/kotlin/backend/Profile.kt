package backend

import kotlinx.serialization.Serializable
import java.util.regex.Pattern

@Serializable
internal data class Avatar(val background: Int, val foreground: Int, val text: String) {
    companion object {
        private val colors = listOf(0xFFFFD6DE, 0xFFFFE1BC, 0xFFFFEFAE, 0xFFBDEDD3, 0xFFBFDEFF, 0xFFE1D5FF)
        private val icons = listOf("★", "♥", "☀", "♞", "✿", "♫", "✦", "☘", "☂", "◆")

        fun random() = Avatar(colors.random().toInt(), 0xFF443266.toInt(), icons.random())
    }
}

@Serializable
internal data class Profile(
    val name: String,
    val status: String,
    val avatar: Avatar,
    val setupCompleted: Boolean,
)

/** Omitted fields keep their stored values. An explicit skip never accepts draft values. */
@Serializable
internal data class ProfilePatch(
    val name: String? = null,
    val status: String? = null,
    val avatar: Avatar? = null,
    val skip: Boolean = false,
) {
    fun validate(current: Profile) {
        val fields = listOfNotNull(name, status, avatar).size
        if (skip) {
            if (fields != 0) throw ApiError(400)
            return
        }
        if (fields == 0 || !current.setupCompleted && fields != 3) throw ApiError(400)
        name?.let(::checkProfileName)
        status?.let { checkLine(it, 48) }
        avatar?.let {
            if (it.text.isBlank() || it.background ushr 24 != 255 || it.foreground ushr 24 != 255) {
                throw ApiError(400)
            }
            checkLine(it.text, 16)
        }
    }
}

internal fun checkProfileName(name: String) {
    // Keep the existing contact API's UTF-16 bound in addition to the display limit.
    if (name.isBlank() || name.length > 80 || name != name.trim()) throw ApiError(400)
    checkLine(name, 16)
}

private fun checkLine(value: String, limit: Int) {
    if (value.any { it.isISOControl() || it == '\u2028' || it == '\u2029' } ||
        value.codePoints().anyMatch { it in 0xD800..0xDFFF } ||
        grapheme.matcher(value).results().limit(limit + 1L).count() > limit
    ) throw ApiError(400)
}

private val grapheme: Pattern = Pattern.compile("\\X")
