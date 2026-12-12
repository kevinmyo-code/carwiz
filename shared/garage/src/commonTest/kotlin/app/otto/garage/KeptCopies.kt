package app.otto.garage

class KeptCopies : SetAside {
    val texts = mutableListOf<String>()

    override suspend fun keep(text: String) {
        texts += text
    }
}
