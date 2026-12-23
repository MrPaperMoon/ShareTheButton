package mrpapermoon.customebutton.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Typeface
import android.icu.text.BreakIterator
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import mrpapermoon.customebutton.entity.Avatar
import java.util.Locale
import kotlin.math.roundToInt

/** Center the visible glyphs, including fallback emoji fonts with different ascents and descents. */
@Composable
internal fun UserAvatar(avatar: Avatar, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size)
            .clip(CircleShape)
            .background(Color(avatar.background))
            .semantics { text = AnnotatedString(avatar.text) }
            .drawWithCache {
                val side = (this.size.minDimension * 0.70f).roundToInt().coerceAtLeast(1)
                val layout = avatarLayout(avatar, side)
                val glyphCenter = layout.visibleCenter()
                onDrawBehind {
                    drawContext.canvas.nativeCanvas.withTranslation(
                        center.x - glyphCenter.x, center.y - glyphCenter.y
                    ) { layout.draw(this) }
                }
            }
    )
}

// A plain symbol uses the chosen text color. Leave emoji sequences and the saved value intact.
private fun avatarLabel(value: String): String = buildString {
    val boundaries = BreakIterator.getCharacterInstance(Locale.ROOT)
    boundaries.setText(value)
    var start = boundaries.first()
    var end = boundaries.next()
    while (end != BreakIterator.DONE) {
        val glyph = value.substring(start, end)
        append(glyph)
        if (glyph.length == 1 && glyph in profileSymbols) append('\uFE0E')
        start = end
        end = boundaries.next()
    }
}

private fun avatarLayout(avatar: Avatar, side: Int): StaticLayout {
    val text = avatarLabel(avatar.text)
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = avatar.foreground
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
    }
    fun layout(fontSize: Int): StaticLayout {
        paint.textSize = fontSize.toFloat()
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, side)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
    }

    var low = 1
    var high = side
    while (low < high) {
        val mid = (low + high + 1) / 2
        val candidate = layout(mid)
        if (candidate.height <= side && candidate.lineCount <= 3) low = mid else high = mid - 1
    }
    return layout(low)
}

// Font metrics include uneven transparent margins for some symbols and color emoji.
// Measure the ink once in a small mask, then draw the original layout at full resolution.
private fun StaticLayout.visibleCenter(): PointF {
    val side = 192
    val inset = 16f
    val scale = (side - 2 * inset) / maxOf(width, height)
    val mask = createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(mask)
    canvas.translate(inset, inset)
    canvas.scale(scale, scale)
    draw(canvas)
    val pixels = IntArray(side * side)
    mask.getPixels(pixels, 0, side, 0, 0, side, side)
    mask.recycle()
    var left = side
    var top = side
    var right = -1
    var bottom = -1
    for (i in pixels.indices) {
        if (pixels[i] ushr 24 < 24) continue
        val x = i % side
        val y = i / side
        left = minOf(left, x)
        top = minOf(top, y)
        right = maxOf(right, x)
        bottom = maxOf(bottom, y)
    }
    if (right < left) return PointF(width / 2f, height / 2f)
    return PointF(
        ((left + right + 1) / 2f - inset) / scale,
        ((top + bottom + 1) / 2f - inset) / scale,
    )
}
