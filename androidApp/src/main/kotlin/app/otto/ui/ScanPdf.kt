package app.otto.ui

import android.graphics.Canvas
import android.text.Layout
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

class ScanPdf(page: PrintedScan, private val type: PdfType, private val foot: (page: Int, pages: Int) -> String) : PdfPages {
    private val header = header(page)
    private val placed = paginate(page.sections.flatMap(::section))

    override val count: Int get() = placed.size

    override fun draw(at: Int, canvas: Canvas) {
        canvas.drawColor(PAPER)
        var top = MARGIN
        placed[at].forEach { block ->
            block.draw(canvas, top)
            top += block.height
        }
        PdfPage.foot(canvas, foot(at + 1, placed.size), type)
    }

    private fun paginate(blocks: List<PdfBlock>): List<List<PdfBlock>> {
        val pages = mutableListOf(mutableListOf(header))
        var room = BODY_BOTTOM - MARGIN - header.height
        blocks.forEach { block ->
            if (block.height > room) {
                pages += mutableListOf<PdfBlock>()
                room = BODY_BOTTOM - MARGIN
            }
            pages.last() += block
            room -= block.height
        }
        return pages
    }

    private fun header(page: PrintedScan): PdfBlock = PdfBlock.stack(
        listOf(layout(page.label, paint(type.bold, SMALL, PAPER_MUTED)), layout(page.model, paint(type.display, TITLE, ON_PAPER))) +
            page.facts.map { layout(it, paint(type.text, BODY, ON_PAPER)) } +
            layout(page.source, paint(type.text, SMALL, PAPER_MUTED)),
        below = 0f,
    )

    private fun section(section: PrintedSection): List<PdfBlock> {
        val rows = section.rows.inPairs().map(::rowBlock)
        return listOf(joined(headBlock(section), rows.first())) + rows.drop(1)
    }

    private fun headBlock(section: PrintedSection): PdfBlock {
        val head = layout(section.head, paint(type.bold, SECTION, ON_PAPER))
        val note = section.note?.let { layout(it, paint(type.text, SMALL, PAPER_MUTED)) }
        val ruleAt = SECTION_GAP + head.height + PAD
        return PdfBlock(ruleAt + HEAD_RULE + (note?.let { it.height + PAD } ?: 0f)) { canvas, top ->
            head.drawAt(canvas, MARGIN, top + SECTION_GAP)
            rule(canvas, top + ruleAt, HEAD_RULE, ON_PAPER)
            note?.drawAt(canvas, MARGIN, top + ruleAt + HEAD_RULE + PAD)
        }
    }

    private fun joined(first: PdfBlock, second: PdfBlock) = PdfBlock(first.height + second.height) { canvas, top ->
        first.draw(canvas, top)
        second.draw(canvas, top + first.height)
    }

    private fun rowBlock(row: PdfRow): PdfBlock = when (row) {
        is PdfRow.Readings -> readingsBlock(row.pair)
        is PdfRow.One -> when (val one = row.row) {
            is PrintedScanRow.Code -> codeBlock(one)
            is PrintedScanRow.Line -> lineBlock(one)
            is PrintedScanRow.Reading -> readingsBlock(listOf(one))
        }
    }

    private fun codeBlock(row: PrintedScanRow.Code): PdfBlock {
        val code = layout(row.code, paint(type.mono, CODE, ON_PAPER), CODE_WIDTH)
        val tag = row.tag?.let { layout(it, paint(type.bold, SMALL, PAPER_MUTED), CONTENT_WIDTH - CODE_WIDTH, Layout.Alignment.ALIGN_OPPOSITE) }
        val meaning = layout(row.meaning, paint(type.text, BODY, ON_PAPER))
        return ruled(code.height + UNDER_GAP + meaning.height) { canvas, top ->
            code.drawAt(canvas, MARGIN, top)
            tag?.drawAt(canvas, MARGIN + CODE_WIDTH, top + UNDER_GAP)
            meaning.drawAt(canvas, MARGIN, top + code.height + UNDER_GAP)
        }
    }

    private fun lineBlock(row: PrintedScanRow.Line): PdfBlock {
        val text = layout(row.text, paint(type.text, BODY, ON_PAPER))
        return ruled(text.height.toFloat()) { canvas, top -> text.drawAt(canvas, MARGIN, top) }
    }

    private fun readingsBlock(pair: List<PrintedScanRow.Reading>): PdfBlock {
        val cells = pair.map { reading ->
            layout(reading.name, paint(type.text, BODY, PAPER_MUTED), NAME_WIDTH) to
                layout(reading.value, paint(type.bold, BODY, ON_PAPER), VALUE_WIDTH, Layout.Alignment.ALIGN_OPPOSITE)
        }
        return ruled(cells.maxOf { (name, value) -> maxOf(name.height, value.height) }.toFloat()) { canvas, top ->
            cells.forEachIndexed { at, (name, value) ->
                val left = MARGIN + at * (COLUMN_WIDTH + COLUMN_GAP)
                name.drawAt(canvas, left, top)
                value.drawAt(canvas, left + NAME_WIDTH, top)
            }
        }
    }

    private fun ruled(height: Float, draw: (Canvas, Float) -> Unit) = PdfBlock(height + 2 * PAD + RULE) { canvas, top ->
        draw(canvas, top + PAD)
        rule(canvas, top + height + 2 * PAD, RULE, PAPER_RULE)
    }

    private sealed interface PdfRow {
        data class Readings(val pair: List<PrintedScanRow.Reading>) : PdfRow

        data class One(val row: PrintedScanRow) : PdfRow
    }

    private companion object {
        const val SECTION = 12f
        const val CODE = 13f
        const val SECTION_GAP = 14f
        const val PAD = 4f
        const val UNDER_GAP = 2f
        const val CODE_WIDTH = 300f
        const val COLUMN_GAP = 24f
        const val COLUMN_WIDTH = (CONTENT_WIDTH - COLUMN_GAP) / 2
        const val VALUE_WIDTH = 80f
        const val NAME_WIDTH = COLUMN_WIDTH - VALUE_WIDTH

        fun List<PrintedScanRow>.inPairs(): List<PdfRow> {
            val rows = mutableListOf<PdfRow>()
            forEach { row ->
                val open = (rows.lastOrNull() as? PdfRow.Readings)?.takeIf { it.pair.size == 1 }
                when {
                    row !is PrintedScanRow.Reading -> rows += PdfRow.One(row)
                    open != null -> rows[rows.lastIndex] = PdfRow.Readings(open.pair + row)
                    else -> rows += PdfRow.Readings(listOf(row))
                }
            }
            return rows
        }
    }
}
