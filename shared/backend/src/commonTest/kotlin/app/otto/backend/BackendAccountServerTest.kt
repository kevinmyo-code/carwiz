package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class BackendAccountServerTest {
    private val http = FakeHttp()
    private val server = BackendAccountServer(http, "https://otto.test/")

    @Test
    fun aNonceIsAskedForWithAPost() = runTest {
        http.answer(201, """{"nonce":"n-1","expires_in":600}""")
        val nonce = assertIs<NonceAnswer.Issued>(server.nonce())
        assertEquals("n-1", nonce.nonce)
        assertEquals(HttpRequest(HttpMethod.Post, "https://otto.test/sign_in/nonce"), http.sent.single())
    }

    @Test
    fun aNonceLimitIsTooManyTries() = runTest {
        http.answer(429, """{"error":"too_many_sign_in_requests"}""")
        assertEquals(NonceAnswer.TooManyTries, server.nonce())
    }

    @Test
    fun signingInWithGoogleSendsTheProviderAndItsToken() = runTest {
        http.answer(200, """{"user_id":7,"name":"Kevin","new_user":false}""")
        val signed = assertIs<SignInAnswer.SignedIn>(server.signIn(SignInProvider.Google, ProviderToken.Issued("jwt")))
        assertEquals("Kevin" to false, signed.name to signed.newUser)
        assertEquals("""{"provider":"google","id_token":"jwt"}""", http.sent.single().json)
    }

    @Test
    fun signingInWithAppleAlsoSendsTheAuthorizationCode() = runTest {
        http.answer(200, """{"user_id":7,"name":null,"new_user":true}""")
        server.signIn(SignInProvider.Apple, ProviderToken.Issued("jwt", authorizationCode = "code-1"))
        assertEquals("""{"provider":"apple","id_token":"jwt","authorization_code":"code-1"}""", http.sent.single().json)
    }

    @Test
    fun eachSignInRefusalIsTold() = runTest {
        val answers = listOf(
            HttpAnswer(401, """{"error":"invalid_token"}""") to SignInAnswer.Refused,
            HttpAnswer(429, """{"error":"too_many_sign_in_requests"}""") to SignInAnswer.TooManyTries,
            HttpAnswer(503, """{"error":"provider_not_configured"}""") to SignInAnswer.NotSetUp,
            HttpAnswer(503, """{"error":"provider_unavailable"}""") to SignInAnswer.ProviderDown,
            HttpAnswer(503, "<html>bad gateway</html>") to SignInAnswer.ProviderDown,
        )
        answers.forEach { (answer, told) ->
            http.answer(answer.status, answer.body)
            assertEquals(told, server.signIn(SignInProvider.Google, ProviderToken.Issued("jwt")))
        }
    }

    @Test
    fun anUnexpectedSignInAnswerFails() = runTest {
        http.answer(500)
        assertFailsWith<BackendRefused> { server.signIn(SignInProvider.Google, ProviderToken.Issued("jwt")) }
    }

    @Test
    fun renamingPatchesTheProfile() = runTest {
        http.answer(200)
        server.rename("Kevin")
        assertEquals(HttpMethod.Patch, http.sent.single().method)
        assertEquals("""{"name":"Kevin"}""", http.sent.single().json)
    }

    @Test
    fun aProfileOfAnInstallWithNoAccountIsSignedOut() = runTest {
        http.answer(403, """{"error":"not_signed_in"}""")
        assertEquals(ProfileAnswer.SignedOut, server.profile())
    }

    @Test
    fun deletingAnAccountAlreadyGoneIsDone() = runTest {
        listOf(204, 401, 403).forEach { http.answer(it) }
        repeat(3) { server.deleteAccount() }
        assertEquals(List(3) { "https://otto.test/account" }, http.sent.map { it.url })
    }

    @Test
    fun aDeletionTheServerFailedIsAFailure() = runTest {
        http.answer(500)
        assertFailsWith<BackendRefused> { server.deleteAccount() }
    }
}
