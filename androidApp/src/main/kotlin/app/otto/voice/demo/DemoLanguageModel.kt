package app.otto.voice.demo

import app.otto.voice.CarSnapshot
import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class DemoLanguageModel : LanguageModel {
    override suspend fun warmUp(recall: Recall) = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        answerFor(request.car).split(" ").forEachIndexed { index, word ->
            delay(WORD_MS)
            emit(ModelEvent.Text(if (index == 0) word else " $word"))
        }
    }

    private fun answerFor(car: CarSnapshot): String = when (car) {
        CarSnapshot.NoCar -> "Pick a car in your garage first, then call me about it."
        is CarSnapshot.NotScanned -> "I have not seen a scan of the ${car.car} yet. Plug in the adapter and scan it, then ask me again."
        is CarSnapshot.Scanned -> scanned(car)
    }

    private fun scanned(car: CarSnapshot.Scanned): String {
        if (car.codes.isNotEmpty()) {
            val codes = car.codes.joinToString(" ") { "${it.code}: ${it.meaning}." }
            val count = if (car.codes.size == 1) "1 code" else "${car.codes.size} codes"
            return "The ${car.car} has $count. $codes"
        }
        val clear = "The ${car.car} showed no codes at its last scan"
        return if (car.notRead.isEmpty()) "$clear." else "$clear, but that scan could not read the ${car.notRead.joinToString()}."
    }

    private companion object {
        const val WORD_MS = 40L
    }
}
