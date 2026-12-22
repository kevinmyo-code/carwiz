package app.otto.ui

import android.graphics.Canvas
import app.otto.ui.PdfPage.BODY
import app.otto.ui.PdfPage.BODY_BOTTOM
import app.otto.ui.PdfPage.MARGIN
import app.otto.ui.PdfPage.ON_PAPER
import app.otto.ui.PdfPage.PAPER
import app.otto.ui.PdfPage.PAPER_MUTED
import app.otto.ui.PdfPage.SMALL
import app.otto.ui.PdfPage.TITLE
import app.otto.ui.PdfPage.layout
import app.otto.ui.PdfPage.paint

class ScanPdf(page: PrintedScan, private val type: PdfType, private val foot: (page: Int, pages: Int) -> String) : PdfPages {
    private val header = header(page)
    private val placed = paginate(page.sections.flatMap(PdfSections(type)::blocks))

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
}
