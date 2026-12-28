package mrpapermoon.customebutton

import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.repository.RegisteredAccount

/**
 * @property restored False until the first session result.
 * @property account Only a registered account may open its own notifications.
 * @property notice Latest feedback awaiting [InvitationMessageShown].
 * @property pendingPress Latest valid tap. Before restoration it waits for the recipient to be verified.
 */
data class STBState(
    val restored: Boolean = false,
    val account: RegisteredAccount? = null,
    val notice: InvitationNotice? = null,
    val pendingPress: ButtonPress? = null,
)
