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
    val display: TextStyle,
    val state: TextStyle,
    val figure: TextStyle,
    val title: TextStyle,
    val speech: TextStyle,
    val code: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val lead: TextStyle,
    val body: TextStyle,
    val strong: TextStyle,
    val small: TextStyle,
    val label: TextStyle,
) {
    companion object {
        private val condensed = FontFamily(
            Font(R.font.barlow_condensed_medium, FontWeight.Medium),
            Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
            Font(R.font.barlow_condensed_bold, FontWeight.Bold),
        )
        private val semiCondensed = FontFamily(
            Font(R.font.barlow_semi_condensed_regular, FontWeight.Normal),
            Font(R.font.barlow_semi_condensed_medium, FontWeight.Medium),
            Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold),
        )

        private fun style(family: FontFamily, size: Int, weight: FontWeight, tracking: Double, line: Int) = TextStyle(
            fontFamily = family,
            fontSize = size.sp,
            fontWeight = weight,
            letterSpacing = (tracking * size).sp,
            lineHeight = line.sp,
            fontFeatureSettings = "tnum",
        )

        val Cluster = OttoType(
            display = style(condensed, 48, FontWeight.Bold, 0.04, 48),
            state = style(condensed, 44, FontWeight.Bold, 0.01, 46),
            figure = style(condensed, 40, FontWeight.SemiBold, 0.0, 40),
            title = style(condensed, 28, FontWeight.Bold, 0.0, 32),
            speech = style(condensed, 22, FontWeight.Medium, 0.0, 30),
            code = style(condensed, 20, FontWeight.Bold, 0.03, 24),
            heading = style(semiCondensed, 18, FontWeight.SemiBold, 0.0, 24),
            button = style(semiCondensed, 18, FontWeight.SemiBold, 0.01, 24),
            lead = style(semiCondensed, 18, FontWeight.Normal, 0.0, 26),
            body = style(semiCondensed, 16, FontWeight.Normal, 0.0, 24),
            strong = style(semiCondensed, 16, FontWeight.SemiBold, 0.0, 24),
            small = style(semiCondensed, 14, FontWeight.Medium, 0.0, 20),
            label = style(condensed, 14, FontWeight.SemiBold, 0.08, 16),
        )
    }
}
