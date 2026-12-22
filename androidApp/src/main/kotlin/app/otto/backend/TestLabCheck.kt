package app.otto.backend

import android.content.ContentResolver
import android.provider.Settings

object TestLabCheck {
    private const val FIREBASE_TEST_LAB_SETTING = "firebase.test.lab"

    fun deviceOf(resolver: ContentResolver): InstallDevice =
        if (Settings.System.getString(resolver, FIREBASE_TEST_LAB_SETTING) == "true") InstallDevice.TestLab else InstallDevice.Phone
}
