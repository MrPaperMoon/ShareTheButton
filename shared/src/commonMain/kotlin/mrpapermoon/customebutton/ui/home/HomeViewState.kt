package mrpapermoon.customebutton.ui.home

import mrpapermoon.customebutton.entity.SharedButton

/** Local [buttons] displayed on the home screen. The platform exposes pending errors separately. */
data class HomeViewState(
    val buttons: List<SharedButton> = emptyList(),
)
