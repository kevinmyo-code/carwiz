package app.otto.backend

import android.app.Activity
import java.lang.ref.WeakReference

class ShownActivity {
    @Volatile
    private var shown: WeakReference<Activity>? = null

    fun current(): Activity? = shown?.get()

    fun shown(activity: Activity) {
        shown = WeakReference(activity)
    }

    fun hidden(activity: Activity) {
        if (current() === activity) shown = null
    }
}
