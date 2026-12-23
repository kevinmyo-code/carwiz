package app.otto.voice

import kotlin.test.assertEquals

internal fun assertAllGet(vararg kinds: ClipKind, said: List<String>) {
    assertEquals(said.associateWith { kinds.toSet() }, said.associateWith { soundsAfter(it).map(AckSound::kind).toSet() })
}

private fun soundsAfter(said: String): Set<AckSound> = AckChoice.of(said).sounds.toSet()
