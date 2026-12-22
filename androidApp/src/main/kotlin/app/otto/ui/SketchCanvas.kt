package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.Sketch
import app.otto.voice.SketchMark
import app.otto.voice.SketchPoint
import app.otto.voice.SketchTone

@Composable
fun SketchCanvas(sketch: Sketch, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    val measurer = rememberTextMeasurer()
    val numbers = OttoTheme.type.code
    val labels = OttoTheme.type.heading
    Canvas(modifier.aspectRatio((1 / sketch.height).toFloat())) {
        val painter = SketchPainter(this, size.width, colors, measurer, numbers, labels)
        sketch.marks.forEach(painter::paint)
    }
}

private class SketchPainter(
    private val scope: DrawScope,
    private val unit: Float,
    private val colors: OttoColors,
    private val measurer: TextMeasurer,
    private val numbers: TextStyle,
    private val labels: TextStyle,
) {
    fun paint(mark: SketchMark) = with(scope) {
        when (mark) {
            is SketchMark.Stroke -> drawPath(
                Path().apply {
                    moveTo(mark.points.first().offset)
                    mark.points.drop(1).forEach { lineTo(it.offset) }
                },
                mark.tone.color,
                style = Stroke(width = mark.width.px, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            is SketchMark.Slab -> drawRoundRect(
                mark.tone.color,
                topLeft = mark.from.offset,
                size = Size((mark.to.x - mark.from.x).px, (mark.to.y - mark.from.y).px),
                cornerRadius = CornerRadius(mark.corner.px),
            )
            is SketchMark.Dot -> drawCircle(mark.tone.color, mark.radius.px, mark.center.offset)
            is SketchMark.Fill -> drawPath(
                Path().apply {
                    moveTo(mark.points.first().offset)
                    mark.points.drop(1).forEach { lineTo(it.offset) }
                    close()
                },
                mark.tone.color,
            )
            is SketchMark.Label -> words(mark.text, mark.center, labels.copy(color = mark.tone.color), mark.size.px)
            is SketchMark.Pin -> pin(mark)
        }
    }

    private fun DrawScope.pin(pin: SketchMark.Pin) {
        drawCircle(colors.ink, pin.radius.px, pin.center.offset)
        words(pin.number.toString(), pin.center, numbers.copy(color = colors.card), pin.radius.px * NUMBER_SHARE)
    }

    private fun DrawScope.words(text: String, center: SketchPoint, style: TextStyle, size: Float) {
        val laid = measurer.measure(text, style.copy(fontSize = size.toSp(), lineHeight = size.toSp()))
        drawText(laid, topLeft = center.offset - Offset(laid.size.width / 2f, laid.size.height / 2f))
    }

    private val Double.px: Float get() = (this * unit).toFloat()

    private val SketchPoint.offset: Offset get() = Offset(x.px, y.px)

    private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)

    private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)

    private val SketchTone.color: Color
        get() = when (this) {
            SketchTone.Ink -> colors.ink
            SketchTone.Muted -> colors.muted
            SketchTone.Sunk -> colors.sunk
            SketchTone.Off -> colors.segmentOff
            SketchTone.Mid -> colors.sketchEdge
            SketchTone.Card -> colors.card
            SketchTone.Fault -> colors.warning
            SketchTone.OnFault -> colors.onWarning
        }

    private companion object {
        const val NUMBER_SHARE = 1.2f
    }
}
