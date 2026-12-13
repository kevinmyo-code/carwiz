package app.otto.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContrastTest {
    private class Spec(val name: String, val needs: Double, val dark: Double, val light: Double, val colors: (OttoColors) -> Pair<Color, Color>)

    private val text = 4.5
    private val edge = 3.0

    private val specs = listOf(
        Spec("ink on page", text, 17.12, 16.73) { it.ink to it.page },
        Spec("ink on card", text, 15.85, 18.77) { it.ink to it.card },
        Spec("ink on callPage", text, 18.86, 18.77) { it.ink to it.callPage },
        Spec("muted on page", text, 8.58, 7.88) { it.muted to it.page },
        Spec("muted on card", text, 7.94, 8.84) { it.muted to it.card },
        Spec("muted on callPage", text, 9.45, 8.84) { it.muted to it.callPage },
        Spec("fault on page", text, 9.34, 6.06) { it.fault to it.page },
        Spec("fault on card", text, 8.64, 6.80) { it.fault to it.card },
        Spec("onWarning on warning", text, 9.23, 9.23) { it.onWarning to it.warning },
        Spec("onInk on ink", text, 17.12, 18.77) { it.onInk to it.ink },
        Spec("ink on key", text, 14.89, 18.77) { it.ink to it.key },
        Spec("onCall on call", text, 4.60, 4.60) { it.onCall to it.call },
        Spec("onHangUp on hangUp", text, 5.45, 5.45) { it.onHangUp to it.hangUp },
        Spec("onPaper on paper", text, 18.77, 18.77) { it.onPaper to it.paper },
        Spec("paperMuted on paper", text, 8.84, 8.84) { it.paperMuted to it.paper },
        Spec("line on page", edge, 4.49, 4.40) { it.line to it.page },
        Spec("line on card", edge, 4.16, 4.94) { it.line to it.card },
        Spec("line on callPage", edge, 4.95, 4.94) { it.line to it.callPage },
        Spec("bezel on callPage", edge, 4.95, 18.77) { it.bezel to it.callPage },
        Spec("call on page", edge, 4.13, 4.10) { it.call to it.page },
        Spec("call on callPage", edge, 4.55, 4.60) { it.call to it.callPage },
        Spec("hangUp on callPage", edge, 3.84, 5.45) { it.hangUp to it.callPage },
        Spec("warningEdge on page", edge, 9.34, 6.06) { it.warningEdge to it.page },
        Spec("warningEdge on card", edge, 8.64, 6.80) { it.warningEdge to it.card },
    )

    @Test
    fun everySpecPairHasTheRatioTheSpecListsAndClearsItsBar() {
        specs.forEach { spec ->
            val (darkFront, darkBack) = spec.colors(OttoColors.Dark)
            val (lightFront, lightBack) = spec.colors(OttoColors.Light)
            assertEquals(spec.dark, ratio(darkFront, darkBack), "${spec.name}, dark")
            assertEquals(spec.light, ratio(lightFront, lightBack), "${spec.name}, light")
            assertTrue(spec.dark >= spec.needs && spec.light >= spec.needs, "${spec.name} needs ${spec.needs}")
        }
    }

    @Test
    fun theLightTickBarOutlinePassesAndTheCallMeterRestingTickIsDecorative() {
        assertEquals(3.51, ratio(OttoColors.Light.tickOffEdge, OttoColors.Light.page))
        assertEquals(1.42, ratio(OttoColors.Dark.tickOff, OttoColors.Dark.page))
        assertEquals(1.40, ratio(OttoColors.Dark.ink.copy(alpha = 0.16f).compositeOver(OttoColors.Dark.callPage), OttoColors.Dark.callPage))
        assertEquals(1.41, ratio(OttoColors.Light.ink.copy(alpha = 0.16f).compositeOver(OttoColors.Light.callPage), OttoColors.Light.callPage))
    }

    @Test
    fun theBrightAmberFillInLightLeansOnItsKeyline() {
        assertEquals(1.81, ratio(OttoColors.Light.warning, OttoColors.Light.page))
    }

    private fun ratio(front: Color, back: Color): Double {
        val a = front.luminance().toDouble() + 0.05
        val b = back.luminance().toDouble() + 0.05
        return floor(max(a, b) / min(a, b) * 100) / 100
    }
}
