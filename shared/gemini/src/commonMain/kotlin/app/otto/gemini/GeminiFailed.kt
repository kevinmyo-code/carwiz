package app.otto.gemini

class GeminiFailed(what: String, val status: Int? = null) : Exception(what) {
    companion object {
        fun category(code: String): String {
            val upper = code.trim().uppercase()
            val found = CATEGORIES.entries.firstOrNull { upper in it.value }?.key ?: "other"
            return "server_error_$found"
        }

        private val CATEGORIES = mapOf(
            "quota" to setOf("429", "RESOURCE_EXHAUSTED"),
            "auth" to setOf("401", "403", "PERMISSION_DENIED", "UNAUTHENTICATED"),
            "bad_request" to setOf("400", "404", "INVALID_ARGUMENT", "FAILED_PRECONDITION", "NOT_FOUND"),
            "unavailable" to setOf("500", "502", "503", "504", "UNAVAILABLE", "INTERNAL", "DEADLINE_EXCEEDED"),
        )
    }
}
