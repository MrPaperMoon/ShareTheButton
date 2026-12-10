package mrpapermoon.customebutton.qr

import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Encodes a black and white QR image using ZXing on Android. */
class ZxingQrGenerator : QrGenerator {
    override suspend fun generate(link: String): QrImage = withContext(Dispatchers.Default) {
        val matrix = QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 768, 768)
        val pixels = IntArray(matrix.width * matrix.height) { index ->
            if (matrix[index % matrix.width, index / matrix.width]) Color.BLACK else Color.WHITE
        }
        QrImage(matrix.width, matrix.height, pixels)
    }
}
