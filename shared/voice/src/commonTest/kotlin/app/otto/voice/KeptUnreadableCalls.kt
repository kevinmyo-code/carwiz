package app.otto.voice

class KeptUnreadableCalls : UnreadableCalls {
    val texts = mutableListOf<String>()

    override suspend fun keep(text: String) {
        texts += text
    }
}
