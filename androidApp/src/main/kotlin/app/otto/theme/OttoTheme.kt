package app.otto.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalOttoStyle = staticCompositionLocalOf { OttoStyle.Light }

object OttoTheme {
    val colors: OttoColors
        @Composable @ReadOnlyComposable get() = LocalOttoStyle.current.colors

    val type: OttoType
        @Composable @ReadOnlyComposable get() = LocalOttoStyle.current.type

    val shapes: OttoShapes
        @Composable @ReadOnlyComposable get() = LocalOttoStyle.current.shapes
}

@Composable
fun OttoTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val style = OttoStyle.of(dark)
    CompositionLocalProvider(LocalOttoStyle provides style) {
        MaterialTheme(
            colorScheme = materialColors(style.colors, dark),
            typography = Typography(bodyLarge = style.type.body, bodyMedium = style.type.small, labelLarge = style.type.strong),
            shapes = Shapes(
                extraSmall = style.shapes.field,
                small = style.shapes.field,
                medium = style.shapes.field,
                large = style.shapes.card,
                extraLarge = style.shapes.card,
            ),
            content = content,
        )
    }
}

internal fun materialColors(colors: OttoColors, dark: Boolean): ColorScheme {
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = colors.ink,
        onPrimary = colors.onInk,
        background = colors.page,
        onBackground = colors.ink,
        surface = colors.card,
        onSurface = colors.ink,
        surfaceVariant = colors.card,
        onSurfaceVariant = colors.muted,
        surfaceContainerLowest = colors.card,
        surfaceContainerLow = colors.card,
        surfaceContainer = colors.card,
        surfaceContainerHigh = colors.card,
        surfaceContainerHighest = colors.card,
        outline = colors.line,
        outlineVariant = colors.quiet,
        scrim = colors.scrim,
        error = colors.ink,
        onError = colors.onInk,
        errorContainer = colors.card,
        onErrorContainer = colors.ink,
    )
}
