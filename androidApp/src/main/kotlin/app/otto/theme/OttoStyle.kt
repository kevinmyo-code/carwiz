package app.otto.theme

import androidx.compose.runtime.Immutable

@Immutable
data class OttoStyle(val colors: OttoColors, val type: OttoType, val shapes: OttoShapes) {
    companion object {
        val Dark = OttoStyle(OttoColors.Dark, OttoType.Switchboard, OttoShapes.Switchboard)
        val Light = OttoStyle(OttoColors.Light, OttoType.Switchboard, OttoShapes.Switchboard)

        fun of(dark: Boolean): OttoStyle = if (dark) Dark else Light
    }
}
