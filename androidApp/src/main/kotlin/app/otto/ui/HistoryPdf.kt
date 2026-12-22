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

class HistoryPdf(page: PrintedHistory, private val type: PdfType, private val foot: (page: Int, pages: Int) -> String) : PdfPages {
    private val columns = columns(showsCost = page.table?.heads?.cost != null)
    private val placed: List<List<PdfBlock>> = place(page)

    val pages: List<List<PrintedLine>> = placed.map { blocks -> blocks.filterIsInstance<Piece>().map { it.line } }

    override val count: Int get() = placed.size

    override fun draw(at: Int, canvas: Canvas) {
        canvas.drawColor(PAPER)
        var top = MARGIN
        placed[at].forEachIndexed { index, block ->
            if (block.isRow() && placed[at].getOrNull(index - 1).isRow()) rule(canvas, top, RULE, PAPER_RULE)
            block.draw(canvas, top)
            top += block.height
        }
        PdfPage.foot(canvas, foot(at + 1, placed.size), type)
    }

    private fun PdfBlock?.isRow() = (this as? Piece)?.line is PrintedLine.Row

    private fun place(page: PrintedHistory): List<List<PdfBlock>> {
        val sections = PdfSections(type)
        val pages = PagesInTheMaking(header(page))
        page.sections.flatMap(sections::blocks).forEach { pages.add(it) }
        val table = page.table ?: return pages.done
        val heads = tableHead(table.heads)
        val pieces = table.lines.map(::piece)
        pages.add(PdfBlock.joined(sections.head(table.head, table.note), PdfBlock.joined(PdfBlock(TABLE_GAP) { _, _ -> }, heads)), with = pieces.take(2).height())
        pieces.forEachIndexed { index, piece ->
            pages.add(piece, with = if (piece.line is PrintedLine.Year) pieces.drop(index + 1).take(1).height() else 0f, repeating = heads)
        }
        return pages.done
    }

    private fun List<PdfBlock>.height(): Float = sumOf { it.height.toDouble() }.toFloat()

    private class PagesInTheMaking(first: PdfBlock) {
        private val pages = mutableListOf(mutableListOf(first))
        private var room = BODY_BOTTOM - MARGIN - first.height
        val done: List<List<PdfBlock>> get() = pages

        fun add(block: PdfBlock, with: Float = 0f, repeating: PdfBlock? = null) {
            if (block.height + with > room) {
                pages += listOfNotNull(repeating).toMutableList()
                room = BODY_BOTTOM - MARGIN - (repeating?.height ?: 0f)
            }
            pages.last() += block
            room -= block.height
        }
    }

    private fun header(page: PrintedHistory): PdfBlock = PdfBlock.stack(
        listOf(layout(page.label, paint(type.bold, SMALL, PAPER_MUTED)), layout(page.model, paint(type.display, TITLE, ON_PAPER))) +
            page.facts.map { layout(it, paint(type.text, BODY, ON_PAPER)) } +
            listOfNotNull(page.leftOut, page.seal).map { layout(it, paint(type.text, SMALL, PAPER_MUTED)) },
        below = 0f,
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
        const val TABLE_GAP = 8f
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
