package app.otto.backend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class BackendAccountServer(private val http: Http, backend: String) : AccountServer {
    private val root = backend.trimEnd('/')

    override suspend fun nonce(): NonceAnswer {
        val answer = http.send(HttpRequest(HttpMethod.Post, "$root/sign_in/nonce"))
        return when (answer.status) {
            201 -> NonceAnswer.Issued(field(answer.body, "nonce") ?: throw BackendRefused("sign-in nonce answered without a nonce"))
            TOO_MANY -> NonceAnswer.TooManyTries
            else -> throw BackendRefused("sign-in nonce answered ${answer.status}")
        }
    }

    override suspend fun signIn(provider: SignInProvider, token: ProviderToken.Issued): SignInAnswer {
        val body = buildJsonObject {
            put("provider", provider.wire)
            put("id_token", token.idToken)
            token.authorizationCode?.let { put("authorization_code", it) }
        }
        val answer = http.send(HttpRequest(HttpMethod.Post, "$root/sign_in", json = body.toString()))
        return when (answer.status) {
            200 -> signedIn(answer.body)
            BearerHeader.REFUSED -> SignInAnswer.Refused
            TOO_MANY -> SignInAnswer.TooManyTries
            UNAVAILABLE -> if (error(answer.body) == NOT_CONFIGURED) SignInAnswer.NotSetUp else SignInAnswer.ProviderDown
            else -> throw BackendRefused("sign-in answered ${answer.status}")
        }
    }

    override suspend fun signOut() = expect(HttpMethod.Delete, "$root/sign_in", "sign-out", GONE_OR_DONE)

    override suspend fun profile(): ProfileAnswer {
        val answer = http.send(HttpRequest(HttpMethod.Get, "$root/profile"))
        return when (answer.status) {
            200 -> ProfileAnswer.Kept(field(answer.body, "name"))
            in NO_ACCOUNT -> ProfileAnswer.SignedOut
            else -> throw BackendRefused("profile answered ${answer.status}")
        }
    }

    override suspend fun rename(name: String) {
        val answer = http.send(HttpRequest(HttpMethod.Patch, "$root/profile", json = buildJsonObject { put("name", name) }.toString(), answer = AnswerUse.StatusOnly))
        if (answer.status != 200) throw BackendRefused("profile rename answered ${answer.status}")
    }

    override suspend fun deleteAccount() = expect(HttpMethod.Delete, "$root/account", "account deletion", NO_ACCOUNT + 204)

    private suspend fun expect(method: HttpMethod, url: String, what: String, done: Set<Int>) {
        val answer = http.send(HttpRequest(method, url, answer = AnswerUse.StatusOnly))
        if (answer.status !in done) throw BackendRefused("$what answered ${answer.status}")
    }

    private fun signedIn(body: String): SignInAnswer.SignedIn {
        val profile = parsed(body)
        val newUser = profile["new_user"]?.jsonPrimitive?.booleanOrNull ?: throw BackendRefused("sign-in answered without new_user")
        return SignInAnswer.SignedIn(profile["name"]?.jsonPrimitive?.contentOrNull, newUser)
    }

    private fun field(body: String, name: String): String? = parsed(body)[name]?.jsonPrimitive?.contentOrNull

    private fun error(body: String): String? = try {
        field(body, "error")
    } catch (_: BackendRefused) {
        null
    }

    private fun parsed(body: String): JsonObject = try {
        Json.parseToJsonElement(body).jsonObject
    } catch (unreadable: IllegalArgumentException) {
        throw BackendRefused("account answer was unreadable JSON", unreadable)
    }

    private companion object {
        const val TOO_MANY = 429
        const val UNAVAILABLE = 503
        const val NOT_CONFIGURED = "provider_not_configured"
        val GONE_OR_DONE = setOf(204, BearerHeader.REFUSED)
        val NO_ACCOUNT = setOf(BearerHeader.REFUSED, 403)
    }
}
