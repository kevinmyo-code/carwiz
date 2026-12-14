package app.otto.voice.demo

import app.otto.voice.CarSnapshot
import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class DemoLanguageModel : LanguageModel {
    override suspend fun warmUp(recall: Recall) = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        answerFor(request).split(" ").forEachIndexed { index, word ->
            delay(WORD_MS)
            emit(ModelEvent.Text(if (index == 0) word else " $word"))
        }
    }

    private fun answerFor(request: ModelRequest): String =
        if (request.conversation.lastOrNull() is ModelMessage.UserShowed) PHOTO_LINE else answerFor(request.car)

    private fun answerFor(car: CarSnapshot): String = when (car) {
        CarSnapshot.NoCar ->
            "Let's set up your first car. The demo voice cannot save what you tell it, so open the garage and add the car there, then call me about it."
        is CarSnapshot.Guest -> "The demo voice knows only the cars in your garage, so it cannot help with another car."
        is CarSnapshot.NotScanned -> "I have not seen a scan of the ${car.car} yet. Plug in the adapter and scan it, then ask me again."
        is CarSnapshot.Scanned -> scanned(car)
    }

    private fun scanned(car: CarSnapshot.Scanned): String {
        val found = car.codes ?: return "The last scan of the ${car.car} could not read its codes. Turn the ignition on and scan it again."
        if (found.isNotEmpty()) {
            val codes = found.joinToString(" ") { "${it.code}: ${it.meaning}." }
            val count = if (found.size == 1) "1 code" else "${found.size} codes"
            return "The ${car.car} has $count. $codes"
        }
        val clear = "The ${car.car} showed no codes at its last scan"
        return if (car.notRead.isEmpty()) "$clear." else "$clear, but that scan could not read the ${car.notRead.joinToString()}."
    }

    companion object {
        const val PHOTO_LINE = "I got your photo, but the demo voice cannot see it. Tell me what it shows and I will help."
        private const val WORD_MS = 40L
    }
}
