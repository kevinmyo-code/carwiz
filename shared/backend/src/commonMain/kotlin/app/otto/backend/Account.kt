package app.otto.backend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class Account(val provider: SignInProvider, val name: String?) {
    fun saved(): String = buildJsonObject {
        put("provider", provider.wire)
        put("name", name)
    }.toString()

    companion object {
        fun parse(saved: String): Account? = try {
            val fields: JsonObject = Json.parseToJsonElement(saved).jsonObject
            SignInProvider.fromWire(fields["provider"]?.jsonPrimitive?.contentOrNull.orEmpty())?.let { Account(it, fields["name"]?.jsonPrimitive?.contentOrNull) }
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
