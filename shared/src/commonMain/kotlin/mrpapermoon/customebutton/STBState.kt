package mrpapermoon.customebutton

/**
 * @property isLoggedIn Null during session restoration and true for an active session.
 * @property notice Latest feedback awaiting [InvitationMessageShown].
 */
data class STBState(
    val isLoggedIn: Boolean? = null,
    val notice: InvitationNotice? = null,
)
