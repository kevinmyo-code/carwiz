package app.otto.gemini

data class VertexToken(val token: String, val project: String, val region: String)

fun interface VertexTokens {
    suspend fun current(): VertexToken
}

class VertexRoute(private val location: String? = null, private val tokens: VertexTokens) : GeminiStreamRoute {
    override val turnCountUrl: String? = null

    override suspend fun warmUpUrl(): String = host(location ?: tokens.current().region)

    override suspend fun call(model: String, turn: GeminiTurn?): GeminiCall {
        val token = tokens.current()
        val at = location ?: token.region
        val url = "${host(at)}v1/projects/${token.project}/locations/$at/publishers/google/models/$model:streamGenerateContent?alt=sse"
        return GeminiCall(url, mapOf("Authorization" to "Bearer ${token.token}"))
    }

    private companion object {
        val MULTI_REGIONS = setOf("us", "eu")

        fun host(location: String): String = when (location) {
            "global" -> "https://aiplatform.googleapis.com/"
            in MULTI_REGIONS -> "https://aiplatform.$location.rep.googleapis.com/"
            else -> "https://$location-aiplatform.googleapis.com/"
        }
    }
}
