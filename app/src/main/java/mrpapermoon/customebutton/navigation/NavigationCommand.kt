package mrpapermoon.customebutton.navigation

internal sealed interface NavigationCommand {
    data class SelectTab(val graph: TabGraph) : NavigationCommand
    data class Open(val route: TabRoute, val replace: TabRoute? = null) : NavigationCommand
    data class ShareExistingButton(val buttonId: String) : NavigationCommand
    data object Back : NavigationCommand
}
