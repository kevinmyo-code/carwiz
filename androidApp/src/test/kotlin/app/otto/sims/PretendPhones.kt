package app.otto.sims

import app.otto.backend.TransportException
import app.otto.voice.ModelLink
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class PretendPhones(folder: File, private val backend: Backend, private val models: ModelLink, private val secrets: Secrets) {
    private val tokens = InstallTokenFiles(folder)

    suspend fun <T> during(talks: List<String>, block: suspend (phoneOf: (String) -> PretendPhone) -> T): T {
        val cars = talks.map(::carOf).distinct()
        require(cars.size <= MOST_PHONES) { "these talks need ${cars.size} pretend phones, and a run registers at most $MOST_PHONES. Pick fewer cars with -Potto.sims.only" }
        val work = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val phones = cars.associateWith { PretendPhone(backend, models, tokens.of(it), work, secrets) }
            phones.forEach { (car, phone) -> register(car, phone) }
            return block { talk -> phones.getValue(carOf(talk)) }
        } finally {
            work.cancel()
            tokens.deleteInstalls(backend.removal)
        }
    }

    private suspend fun register(car: String, phone: PretendPhone) = try {
        currentCoroutineContext().ensureActive()
        phone.register()
    } catch (refused: TransportException) {
        error("no pretend phone for $car: ${secrets.hide(refused.toString())}")
    }

    companion object {
        const val MOST_PHONES = 6
        private const val TALK_MARK = "--"

        fun carOf(talk: String): String = talk.substringBefore(TALK_MARK)
    }
}
