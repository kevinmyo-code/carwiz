package app.otto.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp

private val transcriptFloor = 160.dp

@Composable
fun TranscriptRoom(
    stateBlock: @Composable () -> Unit,
    transcript: @Composable () -> Unit,
    notices: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(stateBlock, transcript, notices),
        modifier = modifier.verticalScroll(rememberScrollState(), reverseScrolling = true),
    ) { (block, lines, notes), constraints ->
        // CONSTRAINT: verticalScroll lifts the max height but keeps the min, so the min height is the room on screen.
        val room = constraints.minHeight
        val natural = constraints.copy(minHeight = 0)
        val top = block.single().measure(natural)
        val foot = notes.single().measure(natural)
        val spare = room - top.height - foot.height
        val floor = minOf(room, transcriptFloor.roundToPx())
        val linesHeight = maxOf(spare, floor)
        val list = lines.single().measure(constraints.copy(minHeight = linesHeight, maxHeight = linesHeight))
        layout(constraints.maxWidth, top.height + linesHeight + foot.height) {
            top.place(0, 0)
            if (spare >= floor) {
                list.place(0, top.height)
                foot.place(0, top.height + linesHeight)
            } else {
                foot.place(0, top.height)
                list.place(0, top.height + foot.height)
            }
        }
    }
}
