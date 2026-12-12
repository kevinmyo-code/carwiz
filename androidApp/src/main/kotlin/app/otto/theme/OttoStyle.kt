package app.otto.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class OttoColors(
    val page: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val quiet: Color,
    val onInk: Color,
    val warning: Color,
    val onWarning: Color,
    val info: Color,
    val onInfo: Color,
)

@Immutable
data class OttoType(
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val strong: TextStyle,
    val small: TextStyle,
    val label: TextStyle,
    val figure: TextStyle,
    val code: TextStyle,
)

@Immutable
data class OttoShapes(
    val card: CornerBasedShape,
    val tile: CornerBasedShape,
    val pill: CornerBasedShape,
    val field: CornerBasedShape,
    val tag: CornerBasedShape,
)

@Immutable
data class OttoStyle(val colors: OttoColors, val type: OttoType, val shapes: OttoShapes) {
    companion object {
        val Standard = OttoStyle(
            colors = OttoColors(
                page = Color(0xFFF4F3EF),
                card = Color(0xFFFFFFFF),
                ink = Color(0xFF17191E),
                muted = Color(0xFF4A4E57),
                line = Color(0xFFC9C6BC),
                quiet = Color(0xFFECEAE4),
                onInk = Color(0xFFFFFFFF),
                warning = Color(0xFFFFF1DC),
                onWarning = Color(0xFF6B4A12),
                info = Color(0xFFE3ECF7),
                onInfo = Color(0xFF1F4470),
            ),
            type = OttoType(
                title = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
                heading = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp),
                body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
                strong = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp),
                small = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                label = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp),
                figure = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp),
                code = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
            ),
            shapes = OttoShapes(
                card = RoundedCornerShape(16.dp),
                tile = RoundedCornerShape(14.dp),
                pill = RoundedCornerShape(50),
                field = RoundedCornerShape(12.dp),
                tag = RoundedCornerShape(10.dp),
            ),
        )
    }
}
