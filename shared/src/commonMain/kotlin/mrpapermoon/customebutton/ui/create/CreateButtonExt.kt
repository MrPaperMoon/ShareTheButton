package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.domain.normalizeButtonText

/** Returns the normalized text and selected color used by all three previews and by saving. */
fun ButtonUiState.forReview(): ButtonUiState = copy(
    title = normalizeButtonText(title),
    actionText = normalizeButtonText(actionText),
    notificationText = normalizeButtonText(notificationText),
)

/** Whether a reviewed draft satisfies the server's text constraints. */
internal val ButtonUiState.isValid: Boolean
    get() = title.fits(BUTTON_LIMIT) &&
        actionText.fits(BUTTON_LIMIT) &&
        notificationText.fits(NOTIFICATION_LIMIT)

private fun String.fits(limit: Int): Boolean = isNotBlank() && length <= limit && none(Char::isISOControl)
