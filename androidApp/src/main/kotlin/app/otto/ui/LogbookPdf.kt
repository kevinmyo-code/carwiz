package app.otto.ui

import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import app.otto.ui.PdfPage.BODY
import app.otto.ui.PdfPage.BODY_BOTTOM
import app.otto.ui.PdfPage.CONTENT_WIDTH
import app.otto.ui.PdfPage.HEAD_RULE
import app.otto.ui.PdfPage.MARGIN
import app.otto.ui.PdfPage.ON_PAPER
import app.otto.ui.PdfPage.PAPER
import app.otto.ui.PdfPage.PAPER_MUTED
import app.otto.ui.PdfPage.PAPER_RULE
import app.otto.ui.PdfPage.RULE
import app.otto.ui.PdfPage.SMALL
import app.otto.ui.PdfPage.TITLE
import app.otto.ui.PdfPage.drawAt
import app.otto.ui.PdfPage.layout
import app.otto.ui.PdfPage.paint
import app.otto.ui.PdfPage.rule

class LogbookPdf(page: PrintedLogbook, private val type: PdfType, private val foot: (page: Int, pages: Int) -> String) : PdfPages {
    private val columns = columns(showsCost = page.heads.cost != null)
    private val header = header(page)
    private val tableHead = tableHead(page.heads)
    private val placed = paginate(page.lines.map(::piece))

    val pages: List<List<PrintedLine>> = placed.map { pieces -> pieces.map { it.line } }

    override val count: Int get() = pages.size

    override fun draw(at: Int, canvas: Canvas) {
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
        PdfPage.foot(canvas, foot(at + 1, placed.size), type)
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

    private fun header(page: PrintedLogbook): PdfBlock = PdfBlock.stack(
        listOf(
            layout(page.label, paint(type.bold, SMALL, PAPER_MUTED)),
            layout(page.model, paint(type.display, TITLE, ON_PAPER)),
            layout(page.vin, paint(type.text, BODY, ON_PAPER)),
            layout(page.summary, paint(type.text, BODY, PAPER_MUTED)),
        ),
        below = HEADER_GAP,
    )

    private fun tableHead(heads: PrintedHeads): PdfBlock {
        val headPaint = paint(type.bold, SMALL, PAPER_MUTED)
        val cells = columns.map { it to layout(heads.of(it.column), headPaint, it.width, it.column.align) }
        val textHeight = cells.maxOf { it.second.height }.toFloat()
        return PdfBlock(textHeight + CELL_PAD + HEAD_RULE) { canvas, top ->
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

    private class Piece(val line: PrintedLine, height: Float, draw: (Canvas, Float) -> Unit) : PdfBlock(height, draw)

    private companion object {
        const val DATE_WIDTH = 64f
        const val FIGURE_WIDTH = 64f
        const val GAP = 12f
        const val CELL_PAD = 6f
        const val HEADER_GAP = 20f
        const val YEAR_GAP = 12f
        const val UNDER_GAP = 2f

        fun columns(showsCost: Boolean): List<Place> {
            val cost = (Column.Cost to FIGURE_WIDTH).takeIf { showsCost }
            val fixed = listOfNotNull(Column.Date to DATE_WIDTH, Column.Miles to FIGURE_WIDTH, cost)
            val what = Column.What to CONTENT_WIDTH - fixed.sumOf { it.second.toDouble() }.toFloat() - fixed.size * GAP
            val widths = listOfNotNull(Column.Date to DATE_WIDTH, Column.Miles to FIGURE_WIDTH, what, cost)
            var x = MARGIN
            return widths.map { (column, width) -> Place(column, x, width).also { x += width + GAP } }
        }
    }
}
