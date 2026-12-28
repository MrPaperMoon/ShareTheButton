package mrpapermoon.customebutton.navigation

/** Navigation for one back stack entry. A command from a previous visit is ignored. */
interface Navigator {
    /**
     * Whether this entry is on top at the time of a gesture or callback, even during its entrance.
     * Navigation commands still require a resumed entry.
     */
    val isCurrent: Boolean

    /** Open [route], optionally removing [replace] and the entries above it. */
    fun open(route: TabRoute, replace: TabRoute? = null)

    /** Switch tabs, retaining the current tab's stack. */
    fun selectTab(tab: STBBottomNavigationTab)

    /** Pop the current destination. */
    fun back()
}
