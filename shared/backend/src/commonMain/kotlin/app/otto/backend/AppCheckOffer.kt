package app.otto.backend

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class AppCheckOffer(val challenge: String, val nonce: String) {
    companion object {
        fun inside(answer: JsonObject): AppCheckOffer? {
            val offer = answer["app_check"] as? JsonObject ?: return null
            return AppCheckOffer(offer.text("challenge") ?: return null, offer.text("nonce") ?: return null)
        }

        private fun JsonObject.text(name: String): String? =
            (get(name) as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
    }
}
