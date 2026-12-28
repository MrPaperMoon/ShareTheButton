package mrpapermoon.customebutton.navigation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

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

    fun forEntry(sourceId: String, isCurrentEntry: () -> Boolean): Navigator = object : Navigator {
        override val isCurrent: Boolean
            get() = isCurrentEntry()

        override fun open(route: TabRoute, replace: TabRoute?) {
            submit(sourceId, NavigationCommand.Open(route, replace))
        }

        override fun selectTab(tab: STBBottomNavigationTab) {
            this@NavigationViewModel.selectTab(sourceId, tab)
        }

        override fun back() {
            submit(sourceId, NavigationCommand.Back)
        }
    }

    /** The bar already knows the active entry, so it can switch tabs directly. */
    fun selectTab(sourceId: String, tab: STBBottomNavigationTab) {
        val graph = tab.graph ?: return
        submit(sourceId, NavigationCommand.SelectTab(graph))
    }

    private fun submit(sourceId: String, command: NavigationCommand) {
        pending.compareAndSet(null, Request(sourceId, command))
    }
}
