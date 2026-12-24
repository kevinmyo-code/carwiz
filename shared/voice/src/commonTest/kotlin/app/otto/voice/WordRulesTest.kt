package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class WordRulesTest {
    @Test
    fun theSentenceThatBuildsTheRulesRunsThroughAllOfThem() {
        assertEquals(AckChoice.entries.last(), AckChoice.of(WordRules.A_PLAIN_FACT))
        assertEquals(emptyList(), AskedLookUp.due(cue = null, WordRules.A_PLAIN_FACT, before = emptyList(), gtiWithACatalystCode, obdLinkConnected))
    }
}
