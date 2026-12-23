package app.otto.garage

data class TransferLink(val code: String, val key: String) {
    companion object {
        const val APP_SCHEME = "otto-car"
        private val CODE = Regex("[A-Za-z0-9_-]{22}")
        private val KEY = Regex("[A-Za-z0-9_-]{43}")
        private val IN_APP = Regex("$APP_SCHEME://car/([^/]+)/([^/]+)")

        fun of(code: String, key: String): TransferLink? = if (CODE.matches(code) && KEY.matches(key)) TransferLink(code, key) else null

        fun isCarLink(url: String): Boolean = url.startsWith("$APP_SCHEME:")

        fun opened(url: String): TransferLink? = IN_APP.matchEntire(url)?.destructured?.let { (code, key) -> of(code, key) }
    }
}
