package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals

class ToolSchemaTest {
    @Test
    fun aToolWithoutParametersStillHasASchema() {
        assertEquals("""{"type":"object","properties":{}}""", ToolSchema.parameters(OttoTool.ReadFreezeFrame, Units.UsCustomary).toString())
    }
}
