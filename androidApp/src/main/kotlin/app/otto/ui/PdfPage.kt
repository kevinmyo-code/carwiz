package app.otto.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withTranslation
import app.otto.R
import app.otto.theme.OttoColors

const val LETTER_WIDTH = 612
const val LETTER_HEIGHT = 792

interface PdfPages {
    val count: Int

    fun draw(at: Int, canvas: Canvas)
}

class PdfType(val text: Typeface, val bold: Typeface, val display: Typeface, val mono: Typeface) {
    companion object {
        fun of(context: Context) = PdfType(
            text = font(context, R.font.red_hat_text_regular),
            bold = font(context, R.font.red_hat_text_bold),
            display = font(context, R.font.red_hat_display_bold),
            mono = font(context, R.font.red_hat_mono_bold),
        )

        private fun font(context: Context, id: Int): Typeface = checkNotNull(ResourcesCompat.getFont(context, id)) { "no font ${context.resources.getResourceName(id)}" }
    }
}

internal object PdfPage {
    const val MARGIN = 54f
    const val CONTENT_WIDTH = LETTER_WIDTH - 2 * MARGIN
    const val BODY_BOTTOM = LETTER_HEIGHT - MARGIN
    const val LINE_GAP = 4f
    const val RULE = 0.75f
    const val HEAD_RULE = 1.5f
    const val TITLE = 20f
    const val BODY = 10f
    const val SMALL = 8f
    private const val FOOT_GAP = 12f
    val PAPER = OttoColors.Light.paper.toArgb()
    val ON_PAPER = OttoColors.Light.onPaper.toArgb()
    val PAPER_MUTED = OttoColors.Light.paperMuted.toArgb()
    val PAPER_RULE = OttoColors.Light.paperRule.toArgb()

    fun paint(typeface: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = size
        this.color = color
    }

    fun layout(text: CharSequence, paint: TextPaint, width: Float = CONTENT_WIDTH, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt()).setAlignment(align).build()

    fun StaticLayout.drawAt(canvas: Canvas, x: Float, y: Float) {
        canvas.withTranslation(x, y) { draw(this) }
    }

    fun rule(canvas: Canvas, y: Float, thickness: Float, color: Int) {
        canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + thickness, Paint().apply { this.color = color })
    }

    fun foot(canvas: Canvas, text: String, type: PdfType) {
        layout(text, paint(type.text, SMALL, PAPER_MUTED)).drawAt(canvas, MARGIN, BODY_BOTTOM + FOOT_GAP)
    }
}

internal open class PdfBlock(val height: Float, val draw: (Canvas, Float) -> Unit) {
    companion object {
        fun joined(first: PdfBlock, second: PdfBlock) = PdfBlock(first.height + second.height) { canvas, top ->
            first.draw(canvas, top)
            second.draw(canvas, top + first.height)
        }

        fun stack(texts: List<StaticLayout>, below: Float) = PdfBlock(texts.sumOf { it.height } + PdfPage.LINE_GAP * (texts.size - 1) + below) { canvas, top ->
            var y = top
            texts.forEach { text ->
                with(PdfPage) { text.drawAt(canvas, MARGIN, y) }
                y += text.height + PdfPage.LINE_GAP
            }
        }
    }
}
