package app.otto.sims

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

object EchoModel : LanguageModel {
    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val heard = request.conversation.filterIsInstance<ModelMessage.UserSaid>().lastOrNull()?.text.orEmpty()
        return flowOf(ModelEvent.Text("This is a scripted reply. You said: $heard"), ModelEvent.Finished(ModelFinish.Stop))
    }
}
