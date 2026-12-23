package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

class ScriptedModel(
    private val warmUp: suspend () -> Unit = {},
    private val prime: suspend () -> Unit = {},
    private val reply: suspend FlowCollector<ModelEvent>.(nth: Int) -> Unit,
) : LanguageModel {
    val asked = mutableListOf<ModelRequest>()
    val primed = mutableListOf<PromptStart>()
    var warmUps = 0
        private set
    var cut = 0
        private set

    override suspend fun warmUp() {
        warmUps++
        warmUp.invoke()
    }

    override suspend fun prime(start: PromptStart) {
        primed += start
        prime.invoke()
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        asked += request
        try {
            reply(asked.size)
        } catch (stopped: CancellationException) {
            cut++
            throw stopped
        }
    }
}
