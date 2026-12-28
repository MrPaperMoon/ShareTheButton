package mrpapermoon.customebutton.ui.notification

import androidx.lifecycle.ViewModel
import mrpapermoon.customebutton.domain.ButtonPress

/**
 * Each notification entry owns the original button and sender snapshot across configuration changes.
 *
 * @property press The verified notification for this recipient.
 */
internal class ButtonNotificationViewModel(val press: ButtonPress) : ViewModel()
