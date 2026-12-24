package mrpapermoon.customebutton.entity

/**
 * Identifies a destination and supplies its concrete navigation path.
 *
 * [Share] encodes a button ID in the path. [Create] and [Review] share one draft.
 *
 * @property path Concrete destination path.
 */
@Suppress("ConstPropertyName")
sealed class Screen(val path: String) {
    /** A section selected inside the main page. */
    sealed class Tab(path: String) : Screen(path)

    /** A full-screen destination above the current section. */
    sealed class Page(path: String) : Screen(path)

    /** The current user's list of buttons. */
    data object Home : Tab("home")

    /** Invitation screen for a local button identified by [buttonId]. */
    data class Share(val buttonId: String) : Page("share/$buttonId") {
        companion object {
            /** Share destination pattern with a `buttonId` argument. */
            const val route = "share/{buttonId}"
        }
    }

    /** Tab listing connected people. */
    data object Contacts : Tab("contacts")

    /** Share a contact invitation above the current tab. */
    data object ContactInvite : Page("contactInvite")

    /** Starts a new button draft at the form. */
    data object Create : Page("create")

    /** Reviews the current draft without saving it. */
    data object Review : Page("create/review")
}
