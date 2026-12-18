package app.otto.gemini

data class VertexToken(val token: String, val project: String, val region: String)

fun interface VertexTokens {
    suspend fun current(): VertexToken
}

class VertexRoute(private val tokens: VertexTokens) : GeminiStreamRoute {
    override val turnCountUrl: String? = null

    override suspend fun warmUpUrl(): String = host(tokens.current().region)

    override suspend fun call(model: String, turn: GeminiTurn?): GeminiCall {
        val token = tokens.current()
        val url = "${host(token.region)}v1/projects/${token.project}/locations/${token.region}/publishers/google/models/$model:streamGenerateContent?alt=sse"
        return GeminiCall(url, mapOf("Authorization" to "Bearer ${token.token}"))
    }

    private companion object {
        const val GLOBAL = "global"

        fun host(region: String): String = if (region == GLOBAL) "https://aiplatform.googleapis.com/" else "https://$region-aiplatform.googleapis.com/"
    }
}
