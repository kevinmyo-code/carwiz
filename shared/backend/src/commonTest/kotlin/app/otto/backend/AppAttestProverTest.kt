package app.otto.backend

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class AppAttestProverTest {
    private val keys = FakeAppAttestKeys()
    private val prover = AppAttestProver(keys)
    private val hash = ByteArray(32) { (it * 7 + 248).toByte() }
    private val nonce = Base64.UrlSafe.encode(hash).trimEnd('=')
    private val otherNonce = Base64.UrlSafe.encode(ByteArray(32)).trimEnd('=')
    private val unavailable = AppAttestFailed("server_unavailable", tryAgain = true)

    @Test
    fun aNewKeyIsAttestedOverTheThirtyTwoBytesOfTheNonce() = runTest {
        keys.attestation = byteArrayOf(-5, -1, -65, 0)

        assertEquals(AppProof.AppAttest("key-1", "+/+/AA=="), prover.prove(nonce))
        assertEquals(43, nonce.length)
        assertContentEquals(hash, keys.attested.single().second)
    }

    @Test
    fun aPhoneWithoutAppAttestSaysSoAndMakesNoKey() = runTest {
        keys.supported = false

        assertEquals(AppProof.Missing("app_attest_unsupported", tryAgain = false), prover.prove(nonce))
        assertEquals(0, keys.made)
    }

    @Test
    fun whenAppleIsUnavailableTheSameKeyIsTriedAgainForTheSameNonce() = runTest {
        keys.failures += unavailable

        assertEquals(AppProof.Missing("server_unavailable", tryAgain = true), prover.prove(nonce))
        assertEquals(AppProof.AppAttest("key-1", ""), prover.prove(nonce))
        assertEquals(listOf("key-1", "key-1"), keys.attested.map { it.first })
    }

    @Test
    fun anotherNonceGetsAnotherKey() = runTest {
        keys.failures += unavailable

        prover.prove(nonce)

        assertEquals(AppProof.AppAttest("key-2", ""), prover.prove(otherNonce))
    }

    @Test
    fun anyOtherErrorThrowsTheKeyAway() = runTest {
        keys.failures += AppAttestFailed("invalid_key", tryAgain = false)

        assertEquals(AppProof.Missing("invalid_key", tryAgain = false), prover.prove(nonce))
        assertEquals(AppProof.AppAttest("key-2", ""), prover.prove(nonce))
    }

    @Test
    fun anAttestedKeyIsNeverUsedTwice() = runTest {
        prover.prove(nonce)

        assertEquals(AppProof.AppAttest("key-2", ""), prover.prove(nonce))
    }

    @Test
    fun aNonceThatIsNotUrlSafeBase64MakesNoKey() = runTest {
        assertFailsWith<IllegalArgumentException> { prover.prove("not a nonce!") }
        assertEquals(0, keys.made)
    }

    private class FakeAppAttestKeys : AppAttestKeys {
        override var supported = true
        var attestation = ByteArray(0)
        var made = 0
        val failures = ArrayDeque<AppAttestFailed>()
        val attested = mutableListOf<Pair<String, ByteArray>>()

        override suspend fun generate(): String = "key-${++made}"

        override suspend fun attest(keyId: String, clientDataHash: ByteArray): ByteArray {
            attested += keyId to clientDataHash
            failures.removeFirstOrNull()?.let { throw it }
            return attestation
        }
    }
}
