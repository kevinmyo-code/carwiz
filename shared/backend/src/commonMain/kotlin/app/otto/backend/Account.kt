package app.otto.backend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class Account(val provider: SignInProvider, val name: String?, val agreed: String? = null) {
    fun saved(): String = buildJsonObject {
        put("provider", provider.wire)
        put("name", name)
        put("agreed", agreed)
    }.toString()

    companion object {
        fun parse(saved: String): Account? = try {
            val fields: JsonObject = Json.parseToJsonElement(saved).jsonObject
            fun text(field: String): String? = fields[field]?.jsonPrimitive?.contentOrNull
            SignInProvider.fromWire(text("provider").orEmpty())?.let { Account(it, text("name"), text("agreed")) }
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(val account: Account) : AccountState
}

enum class SignInEnd { SignedIn, Cancelled, NotSetUp, TooManyTries, Unreachable, Failed }
