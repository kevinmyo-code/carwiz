package app.otto.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
data class OttoShapes(
    val card: CornerBasedShape,
    val tile: CornerBasedShape,
    val field: CornerBasedShape,
    val thumbnail: CornerBasedShape,
    val tag: CornerBasedShape,
    val button: CornerBasedShape,
    val key: CornerBasedShape,
    val banner: CornerBasedShape,
) {
    companion object {
        private val block = RoundedCornerShape(28.dp)
        private val pill = RoundedCornerShape(percent = 50)

        val Switchboard = OttoShapes(
            card = block,
            tile = RoundedCornerShape(24.dp),
            field = RoundedCornerShape(16.dp),
            thumbnail = RoundedCornerShape(12.dp),
            tag = pill,
            button = pill,
            key = CircleShape,
            banner = block,
        )
    }
}
