package app.otto.storage

import androidx.core.content.FileProvider

fun forgetSharedPaths() {
    val pathsByAuthority = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>
    pathsByAuthority.clear()
}
