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
    val tag: CornerBasedShape,
    val button: CornerBasedShape,
    val key: CornerBasedShape,
    val banner: CornerBasedShape,
) {
    companion object {
        private val square = RoundedCornerShape(0.dp)
        private val control = RoundedCornerShape(2.dp)

        val Cluster = OttoShapes(
            card = square,
            tile = square,
            field = control,
            tag = control,
            button = control,
            key = CircleShape,
            banner = control,
        )
    }
}
