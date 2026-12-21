package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteHoldsTest {
    private val holds = RouteHolds(VoiceLog {})

    @Test
    fun aLossDuringASpokenCallHoldsItAndRemembersTheModeToBringBack() {
        holds.routed(AudioMode.Handset)

        assertTrue(holds.lost(HoldCause.Loss))

        assertEquals(CallHold.Held(HoldCause.Loss), holds.holds.value)
        assertEquals(AudioMode.Handset, holds.heldMode)
    }

    @Test
    fun anySpokenRouteThatWorksEndsTheHold() {
        holds.routed(AudioMode.Speaker)
        holds.lost(HoldCause.Loss)

        holds.routed(AudioMode.Handset)

        assertEquals(CallHold.Released, holds.holds.value)
        assertNull(holds.heldMode)
    }

    @Test
    fun aHoldSurvivesChatOnlyAndEndsWhenTheUserGoesBackToSpeaker() {
        holds.routed(AudioMode.Speaker)
        holds.lost(HoldCause.Loss)

        holds.routed(AudioMode.ChatOnly)
        assertNull(holds.heldMode)
        assertEquals(CallHold.Held(HoldCause.Loss), holds.holds.value)

        holds.routed(AudioMode.Speaker)
        assertEquals(CallHold.Released, holds.holds.value)
    }

    @Test
    fun aLossWithNoSpokenRouteHoldsNothing() {
        assertFalse(holds.lost(HoldCause.Loss))
        holds.routed(AudioMode.Speaker)
        holds.unrouted()
        assertFalse(holds.lost(HoldCause.Loss))

        assertEquals(CallHold.Released, holds.holds.value)
    }
}
