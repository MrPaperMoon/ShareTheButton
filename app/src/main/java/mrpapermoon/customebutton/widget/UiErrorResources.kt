package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.UiError

@StringRes
internal fun UiError.messageResource(): Int = when (this) {
    UiError.Server -> R.string.error_server
    UiError.Input -> R.string.error_input
    UiError.State -> R.string.error_state
}
