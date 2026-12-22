package app.otto.voice

import app.otto.model.CarId
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class BuildFactsCall(private val book: BuildFactsBook, private val timer: TurnTimer) {
    fun telling(opening: Opening, line: String, call: CoroutineScope): BuildFactsTelling? {
        val tells = opening as? Opening.TellsBuild ?: return null
        return BuildFactsTelling(factsEnd = line.indexOf(tells.build) + tells.build.length) { lastFact ->
            call.launch { if (lastFact?.heardOut() != false) save(tells.car) }
        }
    }

    private suspend fun save(car: CarId) {
        try {
            book.told(car)
            timer.buildFactsTold()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            timer.buildFactsNotSaved(failed)
        }
    }
}

internal class BuildFactsTelling(private val factsEnd: Int, private val told: (lastFact: SpokenSentence?) -> Unit) {
    private val said = mutableListOf<SpokenSentence>()
    private var done = false

    fun spoken(next: SpokenSentence) {
        if (said.sumOf { it.chars } >= factsEnd) tellOnce(said.last())
        said += next
    }

    fun shown() = tellOnce(null)

    private fun tellOnce(lastFact: SpokenSentence?) {
        if (done) return
        done = true
        told(lastFact)
    }
}
