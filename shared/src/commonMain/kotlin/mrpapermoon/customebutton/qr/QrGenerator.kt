package mrpapermoon.customebutton.qr

/**
 * Encodes an invitation URI as a QR image.
 *
 * The host supplies the encoder and renders its pixels with the platform UI.
 */
fun interface QrGenerator {
    /**
     * Creates a QR image for the supplied [link].
     *
     * @return Dimensions and packed ARGB pixels in row order.
     */
    suspend fun generate(link: String): QrImage
}

/** Platform-independent QR image with one packed ARGB value per pixel. */
class QrImage(val width: Int, val height: Int, val pixels: IntArray)
