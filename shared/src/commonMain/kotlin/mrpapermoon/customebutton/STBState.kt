package mrpapermoon.customebutton

/**
 * @property accountId Registered account whose profile and navigation belong to this session.
 * @property notice Latest feedback awaiting [InvitationMessageShown].
 */
data class STBState(
    val restored: Boolean = false,
    val accountId: String? = null,
    val notice: InvitationNotice? = null,
) {
    val isLoggedIn: Boolean? get() = if (restored) accountId != null else null
}
