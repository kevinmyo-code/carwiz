package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class RepairKindTest {
    @Test
    fun everyWireNameIsOneTheServerTakesAndNamesOneKind() {
        val form = Regex("[a-z][a-z0-9]*(?:_[a-z0-9]+)*")
        val wires = RepairKind.entries.map { it.wire }
        assertEquals(emptyList(), wires.filterNot { form.matches(it) && it.length <= 40 })
        assertEquals(RepairKind.entries, wires.map(RepairKind::ofWire))
    }
}
