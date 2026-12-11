package app.otto.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalOttoStyle = staticCompositionLocalOf { OttoStyle.Standard }

object OttoTheme {
    val colors: OttoColors
        @Composable @ReadOnlyComposable get() = LocalOttoStyle.current.colors

    val type: OttoType
        @Composable @ReadOnlyComposable get() = LocalOttoStyle.current.type

    val shapes: OttoShapes
        @Composable @ReadOnlyComposable get() = LocalOttoStyle.current.shapes
}

@Composable
fun OttoTheme(style: OttoStyle = OttoStyle.Standard, content: @Composable () -> Unit) {
    val colors = style.colors
    CompositionLocalProvider(LocalOttoStyle provides style) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = colors.ink,
                onPrimary = colors.onInk,
                background = colors.page,
                onBackground = colors.ink,
                surface = colors.card,
                onSurface = colors.ink,
                onSurfaceVariant = colors.muted,
                outline = colors.line,
                surfaceContainerHigh = colors.card,
            ),
            typography = Typography(bodyLarge = style.type.body, bodyMedium = style.type.small, labelLarge = style.type.strong),
            shapes = Shapes(small = style.shapes.tag, medium = style.shapes.field, large = style.shapes.card),
            content = content,
        )
    }
}
