package app.otto.ui

import app.otto.voice.CallState
import kotlin.test.Test
import kotlin.test.assertEquals

class CallMeterTest {
    private fun lit(motion: MeterMotion) = (0 until SegmentRow.CallMeter.count).filter { stillLevel(motion, it) == 1f }.map { it + 1 }

    @Test
    fun withAnimationsOffEachStateDrawsTheSpecsStaticTicks() {
        assertEquals(emptyList(), lit(MeterMotion.Ringing))
        assertEquals((1..15).toList(), lit(MeterMotion.Talking))
        assertEquals((10..15).toList(), lit(MeterMotion.Listening))
        assertEquals(listOf(5, 13, 21), lit(MeterMotion.Thinking))
        assertEquals(emptyList(), lit(MeterMotion.Still))
    }

    @Test
    fun anUnlitTickRestsAt16Percent() {
        assertEquals(0.16f, stillLevel(MeterMotion.Ringing, 0))
    }

    @Test
    fun eachCallStateHasOneWordAndOneMotion() {
        assertEquals(MeterMotion.Ringing, callLook(CallState.PickingUp).motion)
        assertEquals(MeterMotion.Talking, callLook(CallState.Speaking).motion)
        assertEquals(MeterMotion.Listening, callLook(CallState.Listening).motion)
        assertEquals(MeterMotion.Thinking, callLook(CallState.Thinking).motion)
        assertEquals(MeterMotion.Still, callLook(CallState.Ended).motion)
        assertEquals(MeterMotion.Still, callLook(CallState.Dropped).motion)
    }
}
