package app.otto.garage

fun interface SetAside {
    suspend fun keep(text: String)
}
