package app.otto.voice

import kotlin.test.assertEquals

internal fun assertAllGet(vararg kinds: ClipKind, said: List<String>) {
    assertEquals(said.associateWith { kinds.toList() }, said.associateWith { AckChoice.of(it).kinds })
}
