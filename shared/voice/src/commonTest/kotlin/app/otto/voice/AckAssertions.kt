package app.otto.voice

import kotlin.test.assertEquals

internal fun assertAllGet(vararg kinds: ClipKind, said: List<String>) {
    assertEquals(said.associateWith { kinds.toSet() }, said.associateWith { soundsAfter(it).map(AckSound::kind).toSet() })
}

internal fun assertAllHear(vararg sounds: AckSound, said: List<String>) {
    assertEquals(said.associateWith { sounds.toSet() }, said.associateWith(::soundsAfter))
}

internal fun assertAllHearSomethingOtherThan(vararg sounds: AckSound, said: List<String>) {
    assertEquals(emptyMap(), said.associateWith(::soundsAfter).filterValues { heard -> heard.isEmpty() || heard.any(sounds::contains) })
}

private fun soundsAfter(said: String): Set<AckSound> = AckChoice.of(said).sounds.toSet()
