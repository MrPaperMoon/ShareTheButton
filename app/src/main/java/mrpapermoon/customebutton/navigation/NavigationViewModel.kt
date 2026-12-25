package mrpapermoon.customebutton.navigation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import mrpapermoon.customebutton.ui.create.CreateButtonViewState

internal sealed interface TabRoute

internal sealed interface NavigationCommand {
    data class SelectTab(val graph: TabGraph) : NavigationCommand
    data class Open(val route: TabRoute, val replace: TabRoute? = null) : NavigationCommand
    data class ShareExistingButton(val buttonId: String) : NavigationCommand
    data object Back : NavigationCommand
}

/** One pending transition per host. The source identifies a specific visit, even for the same route. */
internal class NavigationViewModel : ViewModel() {
    class Request(val sourceId: String, val command: NavigationCommand)

    private val pending = MutableStateFlow<Request?>(null)

    suspend fun collectCommands(execute: (Request) -> Unit) {
        pending.filterNotNull().collect { request ->
            execute(request)
            pending.compareAndSet(request, null)
        }
    }

    fun selectTab(sourceId: String, tab: STBBottomNavigationTab) {
        val graph = tab.graph ?: return
        submit(sourceId, NavigationCommand.SelectTab(graph))
    }

    fun backFromContacts(sourceId: String) = submit(sourceId, NavigationCommand.SelectTab(HomeGraph))

    fun createButton(sourceId: String) = submit(sourceId, NavigationCommand.Open(ButtonGraph))

    fun shareButton(sourceId: String, buttonId: String) =
        submit(sourceId, NavigationCommand.ShareExistingButton(buttonId))

    suspend fun awaitCreation(sourceId: String, states: Flow<CreateButtonViewState>) {
        states.first { it.createdButtonId != null }
        submit(sourceId, NavigationCommand.Open(ButtonRoute.Share, replace = ButtonRoute.Create))
    }

    fun inviteContact(sourceId: String) = submit(sourceId, NavigationCommand.Open(ContactsRoute.Invite))

    fun back(sourceId: String) = submit(sourceId, NavigationCommand.Back)

    private fun submit(sourceId: String, command: NavigationCommand) {
        pending.compareAndSet(null, Request(sourceId, command))
    }
}
