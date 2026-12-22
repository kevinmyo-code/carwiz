package app.otto.garage

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

internal class SlowFile(private val file: TextFile) : TextFile by file {
    override suspend fun read(): String? {
        delay(1.seconds)
        return file.read()
    }
}
