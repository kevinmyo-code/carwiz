package app.otto.ios

import app.otto.cartools.FrameBar
import app.otto.cartools.FrameLookup
import app.otto.cartools.FrameRow
import app.otto.cartools.FrameSheet
import app.otto.voice.readFigure

sealed class FrameLookupView

class FrameSavedView internal constructor(val readSeconds: Double, val condition: String, val rows: List<FrameRowView>) : FrameLookupView()

object FrameNoneForCodeView : FrameLookupView()

object FrameNotReadView : FrameLookupView()

class FrameRowView internal constructor(val name: String, val figure: String?, val unit: String, val bar: FrameBarView?)

class FrameBarView internal constructor(val dot: Double, val normal: FrameNormalView?)

class FrameNormalView internal constructor(val from: Double, val to: Double, val verdict: String)

internal fun frameLookupView(lookup: FrameLookup): FrameLookupView = when (lookup) {
    is FrameLookup.Saved -> savedView(lookup.sheet)
    FrameLookup.NoneForCode -> FrameNoneForCodeView
    FrameLookup.NotRead -> FrameNotReadView
}

internal fun savedView(sheet: FrameSheet): FrameSavedView =
    FrameSavedView(epochSeconds(sheet.readAt), sheet.condition.name, sheet.rows.map(::rowView))

private fun rowView(row: FrameRow): FrameRowView =
    FrameRowView(row.value.name.replaceFirstChar { it.titlecase() }, row.value.readFigure, row.value.unit, row.bar?.let(::barView))

private fun barView(bar: FrameBar): FrameBarView =
    FrameBarView(bar.dot, bar.normal?.let { FrameNormalView(it.from, it.to, it.verdict.name) })
