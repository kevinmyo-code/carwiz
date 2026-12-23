package app.otto.voice

sealed interface WhyLetGo {
    val wire: String

    data object OnlyANod : WhyLetGo {
        override val wire = "nod"
    }
}
