package app.otto.gemini

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class VertexRouteTest {
    private val handedOut = ArrayDeque<VertexToken>()
    private val route = VertexRoute { handedOut.first() }

    @Test
    fun aGlobalCallGoesToTheGlobalHostWithTheTokenAsABearer() = runTest {
        handedOut += VertexToken("ya29.token-1", "otto-test", "global")

        assertEquals(
            GeminiCall(
                "https://aiplatform.googleapis.com/v1/projects/otto-test/locations/global/publishers/google/models/gemini-3.5-flash-lite:streamGenerateContent?alt=sse",
                mapOf("Authorization" to "Bearer ya29.token-1"),
            ),
            route.call("gemini-3.5-flash-lite", GeminiTurn("call-1")),
        )
    }

    @Test
    fun aRegionalCallGoesToThatRegionsHost() = runTest {
        handedOut += VertexToken("ya29.token-1", "otto-test", "us-central1")

        assertEquals(
            "https://us-central1-aiplatform.googleapis.com/v1/projects/otto-test/locations/us-central1/publishers/google/models/gemini-3.5-flash-lite:streamGenerateContent?alt=sse",
            route.call("gemini-3.5-flash-lite", null).url,
        )
        assertEquals("https://us-central1-aiplatform.googleapis.com/", route.warmUpUrl())
    }

    @Test
    fun aPinnedMultiRegionGoesToItsRegionalEndpointWhateverTheTokensRegion() = runTest {
        handedOut += VertexToken("ya29.token-1", "otto-test", "global")
        val pinned = VertexRoute("us") { handedOut.first() }

        assertEquals(
            "https://aiplatform.us.rep.googleapis.com/v1/projects/otto-test/locations/us/publishers/google/models/gemini-3.8-flash-lite-tts:streamGenerateContent?alt=sse",
            pinned.call("gemini-3.8-flash-lite-tts", null).url,
        )
        assertEquals("https://aiplatform.us.rep.googleapis.com/", pinned.warmUpUrl())
    }

    @Test
    fun aPinnedRegionOverridesTheTokensRegion() = runTest {
        handedOut += VertexToken("ya29.token-1", "otto-test", "global")

        assertEquals("https://europe-west4-aiplatform.googleapis.com/", VertexRoute("europe-west4") { handedOut.first() }.warmUpUrl())
    }

    @Test
    fun eachCallUsesTheTokenThePortHoldsNow() = runTest {
        handedOut += VertexToken("ya29.token-1", "otto-test", "global")
        route.call("gemini-3.5-flash-lite", null)
        handedOut.removeFirst()
        handedOut += VertexToken("ya29.token-2", "otto-test", "global")

        assertEquals(mapOf("Authorization" to "Bearer ya29.token-2"), route.call("gemini-3.5-flash-lite", null).headers)
    }

    @Test
    fun vertexCountsNoTurnsAtOttosBackend() {
        assertNull(route.turnCountUrl)
    }
}
