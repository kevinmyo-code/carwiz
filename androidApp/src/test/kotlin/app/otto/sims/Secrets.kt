package app.otto.sims

import java.util.concurrent.CopyOnWriteArraySet

class Secrets {
    private val known = CopyOnWriteArraySet<String>()

    fun add(secret: String) {
        known += secret
    }

    fun hide(text: String): String = known.fold(text) { shown, secret -> shown.replace(secret, "[secret]") }
}
