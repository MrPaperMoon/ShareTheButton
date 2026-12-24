package mrpapermoon.customebutton.entity

/**
 * Identifies a destination and supplies its concrete navigation path.
 *
 * [Share] encodes a button ID in the path. [Create] and [Review] share one draft.
 *
 * @property path Concrete destination path.
 * @property singleInstance Single-top navigation flag.
 */
@Suppress("ConstPropertyName")
sealed class Screen(val path: String) {
    open val singleInstance = false

    /** Root destination that displays guest entry or the local button list. */
    data object Home : Screen("home") {
        /** Uses single-top navigation for the root destination. */
        override val singleInstance: Boolean
            get() = true
    }

    /** Invitation screen for a local button identified by [buttonId]. */
    data class Share(val buttonId: String) : Screen("share/$buttonId") {
        companion object {
            /** Share destination pattern with a `buttonId` argument. */
            const val route = "share/{buttonId}"
        }
    }

    /** Tab listing connected people. */
    data object Contacts : Screen("contacts")

    /** Share a contact invitation above the current tab. */
    data object ContactInvite : Screen("contactInvite")

    /** Starts a new button draft at the form. */
    data object Create : Screen("create")

    /** Reviews the current draft without saving it. */
    data object Review : Screen("create/review")
}
