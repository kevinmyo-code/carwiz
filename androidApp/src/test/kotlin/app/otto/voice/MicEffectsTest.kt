package app.otto.voice

import android.media.audiofx.AudioEffect
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAudioEffect

@RunWith(RobolectricTestRunner::class)
class MicEffectsTest {
    private val lines = mutableListOf<String>()

    private fun offer(type: UUID) =
        ShadowAudioEffect.addEffect(AudioEffect.Descriptor(type.toString(), UUID.randomUUID().toString(), AudioEffect.EFFECT_PRE_PROCESSING, "test", "test"))

    private val created = mutableMapOf<MicEffect, AudioEffect>()

    private fun attach() = MicEffects.attach(SESSION, lines::add) { effect, session -> effect.create(session)?.also { created[effect] = it } }

    @Test
    fun aPhoneWithNoMicEffectsSaysSoAndAttachesNothing() {
        attach()
        assertEquals(listOf("mic_effects aec=unavailable ns=unavailable agc=unavailable"), lines)
        assertTrue(created.isEmpty())
    }

    @Test
    fun theEchoCancelerAndNoiseSuppressorAreTurnedOnAndTheGainControlIsLeftAsThePhoneSetIt() {
        offer(AudioEffect.EFFECT_TYPE_AEC)
        offer(AudioEffect.EFFECT_TYPE_NS)
        offer(AudioEffect.EFFECT_TYPE_AGC)
        attach()
        assertEquals(listOf("mic_effects aec=on(was=off) ns=on(was=off) agc=off"), lines)
        assertEquals(mapOf(MicEffect.EchoCanceling to true, MicEffect.NoiseSuppression to true, MicEffect.GainControl to false), created.mapValues { it.value.enabled })
    }

    @Test
    fun anEffectThePhoneListsButCannotCreateIsLoggedAsFailed() {
        offer(AudioEffect.EFFECT_TYPE_AEC)
        offer(AudioEffect.EFFECT_TYPE_NS)
        MicEffects.attach(SESSION, lines::add) { effect, session -> if (effect == MicEffect.EchoCanceling) null else effect.create(session) }
        assertEquals(listOf("mic_effects aec=failed ns=on(was=off) agc=unavailable"), lines)
    }

    @Test
    fun anEffectThePhoneAlreadyTurnedOnIsLoggedAsWasOn() {
        offer(AudioEffect.EFFECT_TYPE_AEC)
        MicEffects.attach(SESSION, lines::add) { effect, session -> effect.create(session)?.also { it.enabled = true } }
        assertEquals(listOf("mic_effects aec=on(was=on) ns=unavailable agc=unavailable"), lines)
    }

    @Test
    fun releasingTheMicReleasesEveryEffectItAttached() {
        offer(AudioEffect.EFFECT_TYPE_AEC)
        offer(AudioEffect.EFFECT_TYPE_NS)
        attach().release()
        assertEquals(setOf(MicEffect.EchoCanceling, MicEffect.NoiseSuppression), created.keys)
        created.values.forEach { assertFailsWith<IllegalStateException> { it.enabled } }
    }

    private companion object {
        const val SESSION = 7
    }
}
