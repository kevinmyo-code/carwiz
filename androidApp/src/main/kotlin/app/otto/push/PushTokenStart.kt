package app.otto.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow

fun Context.fetchPushToken(into: MutableStateFlow<String?>) {
    if (FirebaseApp.getApps(this).isEmpty()) return
    FirebaseMessaging.getInstance().token.addOnSuccessListener { into.value = it }
}
