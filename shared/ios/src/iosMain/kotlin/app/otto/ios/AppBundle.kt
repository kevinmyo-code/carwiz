package app.otto.ios

import platform.Foundation.NSBundle

internal object AppBundle {
    val version: String get() = checkNotNull(text(VERSION_KEY)) { "the app bundle has no $VERSION_KEY" }

    val build: Int get() = checkNotNull(text(BUILD_KEY)?.toIntOrNull()) { "the app bundle has no whole number in $BUILD_KEY" }

    private fun text(key: String): String? = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String

    private const val BUILD_KEY = "CFBundleVersion"
    private const val VERSION_KEY = "CFBundleShortVersionString"
}
