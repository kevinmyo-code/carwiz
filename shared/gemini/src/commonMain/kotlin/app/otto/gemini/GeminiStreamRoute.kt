package app.otto.gemini

interface GeminiStreamRoute {
    val turnCountUrl: String?

    suspend fun warmUpUrl(): String

    suspend fun call(model: String, turn: GeminiTurn?): GeminiCall
}

data class GeminiCall(val url: String, val headers: Map<String, String>)
