package mrpapermoon.customebutton

/**
 * Identifies one delivery of [message] to the UI.
 *
 * Two notices with the same message retain distinct identities so the UI can display both.
 */
class InvitationNotice internal constructor(val message: InvitationMessage)
