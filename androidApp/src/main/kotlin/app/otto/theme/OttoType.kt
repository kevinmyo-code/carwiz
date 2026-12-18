package app.otto.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.otto.R

@Immutable
data class OttoType(
    val hero: TextStyle,
    val figure: TextStyle,
    val state: TextStyle,
    val title: TextStyle,
    val subtitle: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val label: TextStyle,
    val code: TextStyle,
    val speech: TextStyle,
    val lead: TextStyle,
    val body: TextStyle,
    val strong: TextStyle,
    val small: TextStyle,
) {
    companion object {
        private val display = FontFamily(
            Font(R.font.red_hat_display_bold, FontWeight.Bold),
            Font(R.font.red_hat_display_extrabold, FontWeight.ExtraBold),
            Font(R.font.red_hat_display_black, FontWeight.Black),
        )
        private val text = FontFamily(
            Font(R.font.red_hat_text_regular, FontWeight.Normal),
            Font(R.font.red_hat_text_medium, FontWeight.Medium),
            Font(R.font.red_hat_text_bold, FontWeight.Bold),
        )
        private val mono = FontFamily(Font(R.font.red_hat_mono_bold, FontWeight.Bold))

        private fun style(family: FontFamily, size: Int, weight: FontWeight, tracking: Double, line: Int) = TextStyle(
            fontFamily = family,
            fontSize = size.sp,
            fontWeight = weight,
            letterSpacing = (tracking * size).sp,
            lineHeight = line.sp,
            fontFeatureSettings = "tnum",
        )

        val Switchboard = OttoType(
            hero = style(display, 48, FontWeight.Black, -0.03, 50),
            figure = style(display, 40, FontWeight.Black, -0.02, 42),
            state = style(display, 34, FontWeight.Black, -0.02, 38),
            title = style(display, 30, FontWeight.ExtraBold, -0.02, 34),
            subtitle = style(display, 22, FontWeight.ExtraBold, -0.01, 28),
            heading = style(display, 17, FontWeight.Bold, 0.0, 23),
            button = style(display, 16, FontWeight.Bold, 0.0, 22),
            label = style(display, 14, FontWeight.Bold, 0.0, 20),
            code = style(mono, 19, FontWeight.Bold, 0.0, 24),
            speech = style(text, 16, FontWeight.Medium, 0.0, 23),
            lead = style(text, 16, FontWeight.Normal, 0.0, 23),
            body = style(text, 15, FontWeight.Normal, 0.0, 22),
            strong = style(text, 15, FontWeight.Bold, 0.0, 22),
            small = style(text, 13, FontWeight.Medium, 0.0, 18),
        )
    }
}
