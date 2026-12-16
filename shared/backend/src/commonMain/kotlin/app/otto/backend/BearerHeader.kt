package app.otto.backend

object BearerHeader {
    const val HEADER = "Authorization"
    const val REFUSED = 401

    fun header(token: String): Pair<String, String> = HEADER to "Bearer $token"
}
