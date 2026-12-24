package mrpapermoon.customebutton.widget

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mrpapermoon.customebutton.qr.QrImage

/** Reserves the same space during QR generation and bitmap conversion. */
@Composable
internal fun InvitationQrCode(qr: QrImage?, @StringRes label: Int) = key(qr) {
    val bitmap by produceState<ImageBitmap?>(null) {
        if (qr != null) {
            value = withContext(Dispatchers.Default) {
                Bitmap.createBitmap(qr.pixels, qr.width, qr.height, Bitmap.Config.ARGB_8888).asImageBitmap()
            }
        }
    }
    val size = Modifier.widthIn(max = 232.dp).fillMaxWidth().aspectRatio(1f)
    val image = bitmap
    if (image == null) {
        Box(
            size
                .shimmer(durationMillis = 800)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.large)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        )
    } else {
        Image(
            bitmap = image,
            contentDescription = stringResource(label),
            modifier = size,
            filterQuality = FilterQuality.None,
        )
    }
}
