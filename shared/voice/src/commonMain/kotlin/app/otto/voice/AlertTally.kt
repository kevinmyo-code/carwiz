package app.otto.voice

sealed interface AlertTally {
    val spent: Boolean

    data class Counted(val used: Int, val limit: Int) : AlertTally {
        override val spent: Boolean get() = used >= limit
    }

    data object Spent : AlertTally {
        override val spent = true
    }
}
