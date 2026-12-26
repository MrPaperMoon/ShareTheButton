package mrpapermoon.customebutton.navigation

/** Navigation for one back stack entry. A command from a previous visit is ignored. */
interface Navigator {
    /** Open [route], optionally removing [replace] and the entries above it. */
    fun open(route: TabRoute, replace: TabRoute? = null)

    /** Switch tabs, retaining the current tab's stack. */
    fun selectTab(tab: STBBottomNavigationTab)

    /** Pop the current destination. */
    fun back()
}
