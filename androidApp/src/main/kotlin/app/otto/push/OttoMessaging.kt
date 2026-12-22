package app.otto.push

import app.otto.OttoApplication
import app.otto.background.postRecall
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class OttoMessaging : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        (application as OttoApplication).graph.pushToken.value = token
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val shown = message.notification ?: return
        postRecall(shown.title.orEmpty(), shown.body.orEmpty(), message.data, shown.tag)
    }
}
