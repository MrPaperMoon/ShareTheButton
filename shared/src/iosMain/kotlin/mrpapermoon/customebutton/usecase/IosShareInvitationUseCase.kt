package mrpapermoon.customebutton.usecase

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/**
 * Sends the invitation URI through the iOS share sheet.
 *
 * @param presenter Returns the visible view controller for the current screen.
 */
class IosShareInvitationUseCase(private val presenter: () -> UIViewController) : ShareInvitationUseCase {
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun invoke(link: String) = withContext(Dispatchers.Main.immediate) {
        val controller = presenter()
        val sheet = UIActivityViewController(activityItems = listOf(link), applicationActivities = null)
        sheet.popoverPresentationController?.let { popover ->
            val view = checkNotNull(controller.view)
            popover.sourceView = view
            popover.sourceRect = view.bounds
        }
        controller.presentViewController(sheet, animated = true, completion = null)
    }
}
