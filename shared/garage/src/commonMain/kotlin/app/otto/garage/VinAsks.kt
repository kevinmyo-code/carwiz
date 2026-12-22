package app.otto.garage

internal class VinAsks {
    private var left = MOST

    val goOn: Boolean get() = left > 0

    fun answered() {
        left = 0
    }

    fun unanswered() {
        left -= 1
    }

    private companion object {
        const val MOST = 3
    }
}
