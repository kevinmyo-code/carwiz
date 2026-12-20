package app.otto.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withTranslation
import app.otto.R
import app.otto.theme.OttoColors

const val LETTER_WIDTH = 612
const val LETTER_HEIGHT = 792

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

class LogbookPdf(page: PrintedLogbook, private val type: PdfType, private val foot: (page: Int, pages: Int) -> String) {
    private val columns = columns(showsCost = page.heads.cost != null)
    private val header = header(page)
    private val tableHead = tableHead(page.heads)
    private val placed = paginate(page.lines.map(::piece))

    val pages: List<List<PrintedLine>> = placed.map { pieces -> pieces.map { it.line } }

    fun draw(at: Int, canvas: Canvas) {
        canvas.drawColor(PAPER)
        var top = MARGIN
        if (at == 0) {
            header.draw(canvas, top)
            top += header.height
        }
        tableHead.draw(canvas, top)
        top += tableHead.height
        placed[at].forEachIndexed { index, piece ->
            if (piece.line is PrintedLine.Row && placed[at].getOrNull(index - 1)?.line is PrintedLine.Row) rule(canvas, top, RULE, PAPER_RULE)
            piece.draw(canvas, top)
            top += piece.height
        }
        layout(foot(at + 1, placed.size), paint(type.text, SMALL, PAPER_MUTED), CONTENT_WIDTH).drawAt(canvas, MARGIN, BODY_BOTTOM + FOOT_GAP)
    }

    private fun paginate(lines: List<Piece>): List<List<Piece>> {
        val pages = mutableListOf(mutableListOf<Piece>())
        var room = BODY_BOTTOM - MARGIN - header.height - tableHead.height
        lines.forEachIndexed { index, piece ->
            val keptWithNext = if (piece.line is PrintedLine.Year) lines.getOrNull(index + 1)?.height ?: 0f else 0f
            if (piece.height + keptWithNext > room && pages.last().isNotEmpty()) {
                pages += mutableListOf<Piece>()
                room = BODY_BOTTOM - MARGIN - tableHead.height
            }
            pages.last() += piece
            room -= piece.height
        }
        return pages
    }

    private fun header(page: PrintedLogbook): Block {
        val texts = listOf(
            layout(page.label, paint(type.bold, SMALL, PAPER_MUTED), CONTENT_WIDTH),
            layout(page.model, paint(type.display, TITLE, ON_PAPER), CONTENT_WIDTH),
            layout(page.vin, paint(type.text, BODY, ON_PAPER), CONTENT_WIDTH),
            layout(page.summary, paint(type.text, BODY, PAPER_MUTED), CONTENT_WIDTH),
        )
        val height = texts.sumOf { it.height } + LINE_GAP * (texts.size - 1) + HEADER_GAP
        return Block(height) { canvas, top ->
            var y = top
            texts.forEach {
                it.drawAt(canvas, MARGIN, y)
                y += it.height + LINE_GAP
            }
        }
    }

    private fun tableHead(heads: PrintedHeads): Block {
        val headPaint = paint(type.bold, SMALL, PAPER_MUTED)
        val cells = columns.map { it to layout(heads.of(it.column), headPaint, it.width, it.column.align) }
        val textHeight = cells.maxOf { it.second.height }.toFloat()
        return Block(textHeight + CELL_PAD + HEAD_RULE) { canvas, top ->
            cells.forEach { (place, cell) -> cell.drawAt(canvas, place.x, top) }
            rule(canvas, top + textHeight + CELL_PAD, HEAD_RULE, ON_PAPER)
        }
    }

    private fun piece(line: PrintedLine): Piece = when (line) {
        is PrintedLine.Year -> {
            val year = layout(line.year, paint(type.bold, BODY, ON_PAPER), CONTENT_WIDTH)
            Piece(line, YEAR_GAP + year.height + CELL_PAD) { canvas, top -> year.drawAt(canvas, MARGIN, top + YEAR_GAP) }
        }
        is PrintedLine.Row -> rowPiece(line)
    }

    private fun rowPiece(line: PrintedLine.Row): Piece {
        val row = line.row
        val cells = columns.associateWith { rowCell(row, it) }
        val what = columns.first { it.column == Column.What }
        val whatHeight = cells.getValue(what).height.toFloat()
        val under = row.under?.let { layout(it, paint(type.text, SMALL, PAPER_MUTED), what.width) }
        val height = maxOf(whatHeight + (under?.let { it.height + UNDER_GAP } ?: 0f), cells.values.maxOf { it.height }.toFloat()) + 2 * CELL_PAD
        return Piece(line, height) { canvas, top ->
            cells.forEach { (place, cell) -> cell.drawAt(canvas, place.x, top + CELL_PAD) }
            under?.drawAt(canvas, what.x, top + CELL_PAD + whatHeight + UNDER_GAP)
        }
    }

    private fun rowCell(row: PrintedRow, place: Place): StaticLayout = when (place.column) {
        Column.Date -> layout(row.day, paint(type.text, BODY, PAPER_MUTED), place.width)
        Column.Miles -> layout(row.miles, paint(type.mono, BODY, ON_PAPER), place.width, place.column.align)
        Column.What -> layout(whatText(row), paint(type.text, BODY, ON_PAPER), place.width)
        Column.Cost -> layout(row.cost, paint(type.mono, BODY, ON_PAPER), place.width, place.column.align)
    }

    private fun whatText(row: PrintedRow): CharSequence {
        val text = SpannableStringBuilder()
        row.tag?.let {
            text.append(it, TypefaceSpan(type.bold), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.append("  ")
        }
        return text.append(row.what)
    }

    private fun paint(typeface: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = size
        this.color = color
    }

    private class TypefaceSpan(private val typeface: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(paint: TextPaint) {
            paint.typeface = typeface
        }

        override fun updateMeasureState(paint: TextPaint) {
            paint.typeface = typeface
        }
    }

    private enum class Column(val align: Layout.Alignment) {
        Date(Layout.Alignment.ALIGN_NORMAL),
        Miles(Layout.Alignment.ALIGN_OPPOSITE),
        What(Layout.Alignment.ALIGN_NORMAL),
        Cost(Layout.Alignment.ALIGN_OPPOSITE),
    }

    private data class Place(val column: Column, val x: Float, val width: Float)

    private fun PrintedHeads.of(column: Column): String = when (column) {
        Column.Date -> date
        Column.Miles -> miles
        Column.What -> what
        Column.Cost -> cost.orEmpty()
    }

    private open class Block(val height: Float, val draw: (Canvas, Float) -> Unit)

    private class Piece(val line: PrintedLine, height: Float, draw: (Canvas, Float) -> Unit) : Block(height, draw)

    private companion object {
        const val MARGIN = 54f
        const val CONTENT_WIDTH = LETTER_WIDTH - 2 * MARGIN
        const val FOOT_GAP = 12f
        const val BODY_BOTTOM = LETTER_HEIGHT - MARGIN
        const val DATE_WIDTH = 64f
        const val FIGURE_WIDTH = 64f
        const val GAP = 12f
        const val CELL_PAD = 6f
        const val LINE_GAP = 4f
        const val HEADER_GAP = 20f
        const val YEAR_GAP = 12f
        const val UNDER_GAP = 2f
        const val RULE = 0.75f
        const val HEAD_RULE = 1.5f
        const val TITLE = 20f
        const val BODY = 10f
        const val SMALL = 8f
        val PAPER = OttoColors.Light.paper.toArgb()
        val ON_PAPER = OttoColors.Light.onPaper.toArgb()
        val PAPER_MUTED = OttoColors.Light.paperMuted.toArgb()
        val PAPER_RULE = OttoColors.Light.paperRule.toArgb()

        fun columns(showsCost: Boolean): List<Place> {
            val cost = (Column.Cost to FIGURE_WIDTH).takeIf { showsCost }
            val fixed = listOfNotNull(Column.Date to DATE_WIDTH, Column.Miles to FIGURE_WIDTH, cost)
            val what = Column.What to CONTENT_WIDTH - fixed.sumOf { it.second.toDouble() }.toFloat() - fixed.size * GAP
            val widths = listOfNotNull(Column.Date to DATE_WIDTH, Column.Miles to FIGURE_WIDTH, what, cost)
            var x = MARGIN
            return widths.map { (column, width) -> Place(column, x, width).also { x += width + GAP } }
        }

        fun layout(text: CharSequence, paint: TextPaint, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt()).setAlignment(align).build()

        fun StaticLayout.drawAt(canvas: Canvas, x: Float, y: Float) {
            canvas.withTranslation(x, y) { draw(this) }
        }

        fun rule(canvas: Canvas, y: Float, thickness: Float, color: Int) {
            canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + thickness, Paint().apply { this.color = color })
        }
    }
}
