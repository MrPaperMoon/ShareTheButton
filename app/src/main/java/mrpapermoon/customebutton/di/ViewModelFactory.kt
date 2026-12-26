package mrpapermoon.customebutton.di

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Creates screen models that need no runtime arguments. */
fun STBGraph.viewModelFactory() = viewModelFactory {
    initializer { stbViewModel }
    initializer { homeViewModel }
    initializer { contactListViewModel }
    initializer { contactInviteViewModel }
    initializer { createButtonViewModel }
    initializer { welcomeViewModel }
}
