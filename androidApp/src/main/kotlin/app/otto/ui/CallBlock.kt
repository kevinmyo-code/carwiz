package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun CallBlock(text: String, about: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onCall = OttoTheme.colors.onCall
    val doors = LocalCallDoors.current
    val door = rememberCallDoor(DoorKind.Block, OttoTheme.shapes.card)
    Layout(
        contents = listOf(
            {
                Column(Modifier.padding(OttoSize.callBlockPadding)) {
                    Text(text, style = OttoTheme.type.hero, color = onCall)
                    about?.let { Text(it, style = OttoTheme.type.body, color = onCall) }
                }
            },
            { DialMark(onCall, with(door) { Modifier.asDoorDial() }.size(OttoSize.dialMark), drawn = { !door.isCarried() }) },
        ),
        modifier = with(door) { modifier.asDoor() }
            .clip(OttoTheme.shapes.card)
            .background(OttoTheme.colors.call)
            .clickable(role = Role.Button, onClick = { doors?.tap(door); onClick() })
            .semantics(mergeDescendants = true) {},
        measurePolicy = DialAboveWords,
    )
}

private val DialAboveWords = MultiContentMeasurePolicy { (wordsPart, dialPart), constraints ->
    val width = constraints.maxWidth
    val words = wordsPart.single().measure(Constraints(minWidth = width, maxWidth = width))
    val dial = dialPart.single().measure(Constraints())
    val height = maxOf(constraints.minHeight, words.height)
    val wordsTop = height - words.height
    val dialBottom = wordsTop + (OttoSize.callBlockPadding - OttoSpace.near).roundToPx()
    layout(width, height) {
        dial.placeRelative(
            x = width - dial.width + OttoSize.dialPastRight.roundToPx(),
            y = minOf(-OttoSize.dialPastTop.roundToPx(), dialBottom - dial.height),
        )
        words.placeRelative(0, wordsTop)
    }
}
