package mrpapermoon.customebutton.di

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Each owner retains its own instance, including the button subgraph shared by both screens. */
fun STBGraph.viewModelFactory() = viewModelFactory {
    initializer { stbViewModel }
    initializer { homeViewModel }
    initializer { contactListViewModel }
    initializer { contactInviteViewModel }
    initializer { welcomeViewModel }
    initializer { buttonViewModel }
}
