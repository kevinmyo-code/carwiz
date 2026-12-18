package app.otto.cartesia

class CartesiaFailed(what: String, val status: Int? = null) : Exception(what) {
    companion object {
        const val NO_ANSWER = 0
        const val BODY_CHARS = 1_000

        fun refused(what: String, status: Int, body: String) = CartesiaFailed("$what refused: $status ${body.take(BODY_CHARS)}".trimEnd(), status)

        fun closed(what: String, code: Int) = CartesiaFailed("$what closed: $code", code)
    }
}
