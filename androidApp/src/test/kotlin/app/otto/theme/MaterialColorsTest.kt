package app.otto.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class MaterialColorsTest {
    @Test
    fun aMaterialErrorDrawsInInkBecauseAmberIsKeptForCarFaults() {
        listOf(OttoColors.Dark to true, OttoColors.Light to false).forEach { (colors, dark) ->
            val scheme = materialColors(colors, dark)
            assertEquals(colors.ink, scheme.error)
            assertNotEquals(colors.fault, scheme.error)
            assertEquals(colors.card, scheme.errorContainer)
            assertEquals(colors.ink, scheme.onErrorContainer)
        }
    }
}
