package mrpapermoon.customebutton.usecase

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
/** Sends the invitation URI through the Android Sharesheet. */
class AndroidShareInvitationUseCase(context: Context) : ShareInvitationUseCase {
    private val context = context.applicationContext

    override suspend fun invoke(link: String) = withContext(Dispatchers.Main.immediate) {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, link)
        val chooser = Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
