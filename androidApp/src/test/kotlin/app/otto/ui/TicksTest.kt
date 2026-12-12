package app.otto.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class TicksTest {
    @Test
    fun theCallMeterSharesA328DpRowInto24TicksOf10Point54Dp() {
        assertEquals(10.54f, TickRow.CallMeter.tickWidth(328.dp).value, 0.005f)
    }

    @Test
    fun aTickLeansByHalfItsHeightTimesTan14Degrees() {
        assertEquals(1.5f, TickRow.CallMeter.lean.value, 0.01f)
        assertEquals(1.0f, TickRow.Checklist.lean.value, 0.01f)
    }

    @Test
    fun theLastTickEndsAtTheRowsEndPadding() {
        val row = TickRow.Monitors
        val last = row.corners(row.count - 1, 120.dp)
        assertEquals(120f - 12f, (last[1].x - row.lean).value, 0.01f)
        assertEquals(2f, (row.corners(0, 120.dp)[3].x + row.lean).value, 0.01f)
    }

    @Test
    fun theTopEdgeSitsRightOfTheBottomEdge() {
        val corners = TickRow.Checklist.corners(3, 200.dp)
        assertEquals(2 * TickRow.Checklist.lean.value, (corners[0].x - corners[3].x).value, 0.01f)
        assertEquals(0f, corners[0].y.value)
        assertEquals(8f, corners[3].y.value)
    }
}
