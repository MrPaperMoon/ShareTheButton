package mrpapermoon.customebutton

import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.repository.RegisteredAccount
import mrpapermoon.customebutton.ui.navigation.NavigationEvent

/**
 * @property restored False until the first session result.
 * @property account Only a registered account may open its own notifications.
 * @property notice Latest feedback awaiting [InvitationMessageShown].
 * @property pendingPress Latest notification tap, including one received before session restoration.
 */
data class STBState(
    val restored: Boolean = false,
    val account: RegisteredAccount? = null,
    val notice: InvitationNotice? = null,
    val pendingPress: ButtonPress? = null,
) {
    val isLoggedIn: Boolean? get() = if (restored) account != null else null

    /** The host may dispatch this command once the active account matches the recipient. */
    val pendingNavigation: NavigationEvent?
        get() {
            val press = pendingPress ?: return null
            if (!restored || account?.contactId != press.recipientId) return null
            return NavigationEvent.NavigateTo(Screen.ButtonNotification(press))
        }
}
