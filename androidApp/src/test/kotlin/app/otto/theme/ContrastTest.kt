package app.otto.theme

import androidx.compose.ui.graphics.Color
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
        Spec("ink on page", text, 17.24, 15.88) { it.ink to it.page },
        Spec("ink on card", text, 15.41, 18.46) { it.ink to it.card },
        Spec("ink on sunk", text, 13.08, 15.14) { it.ink to it.sunk },
        Spec("muted on page", text, 8.37, 6.65) { it.muted to it.page },
        Spec("muted on card", text, 7.48, 7.74) { it.muted to it.card },
        Spec("muted on sunk", text, 6.35, 6.34) { it.muted to it.sunk },
        Spec("fault on page", text, 10.57, 5.84) { it.fault to it.page },
        Spec("fault on card", text, 9.44, 6.80) { it.fault to it.card },
        Spec("fault on sunk", text, 8.01, 5.57) { it.fault to it.sunk },
        Spec("onAlert on alert", text, 10.61, 12.74) { it.onAlert to it.alert },
        Spec("onWarning on warning", text, 9.23, 9.23) { it.onWarning to it.warning },
        Spec("onInk on ink", text, 17.24, 18.46) { it.onInk to it.ink },
        Spec("onCall on call", text, 4.60, 4.60) { it.onCall to it.call },
        Spec("onCall on callPage", text, 4.60, 4.60) { it.onCall to it.callPage },
        Spec("onCall on callKey", text, 5.99, 5.99) { it.onCall to it.callKey },
        Spec("hangUp on onCall", text, 5.45, 5.45) { it.hangUp to it.onCall },
        Spec("onPaper on paper", text, 18.77, 18.77) { it.onPaper to it.paper },
        Spec("paperMuted on paper", text, 8.84, 8.84) { it.paperMuted to it.paper },
        Spec("line on page", edge, 5.14, 4.35) { it.line to it.page },
        Spec("line on card", edge, 4.59, 5.06) { it.line to it.card },
        Spec("line on sunk", edge, 3.90, 4.15) { it.line to it.sunk },
        Spec("call on page", edge, 4.16, 3.95) { it.call to it.page },
        Spec("call on onCall", edge, 4.60, 4.60) { it.call to it.onCall },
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

    private fun ratio(front: Color, back: Color): Double {
        val a = front.luminance().toDouble() + 0.05
        val b = back.luminance().toDouble() + 0.05
        return floor(max(a, b) / min(a, b) * 100) / 100
    }
}
