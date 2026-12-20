package app.otto.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.otto.OttoApplication
import app.otto.voice.voiceLog

class InjectedTurnReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as OttoApplication
        val log = voiceLog(app.debugLog)
        val words = intent.getStringExtra(TEXT)?.trim().orEmpty()
        val call = app.graph.currentCall.call.value?.takeIf { app.graph.currentCall.onACall }
        when {
            words.isEmpty() -> log.write("debug_say ignored reason=no_text")
            call == null -> log.write("debug_say ignored reason=no_call")
            else -> call.inject(words)
        }
    }

    companion object {
        const val TEXT = "text"
    }
}
