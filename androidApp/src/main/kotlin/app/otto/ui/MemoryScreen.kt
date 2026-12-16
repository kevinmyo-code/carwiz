package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.model.CarId
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.CallNote
import app.otto.voice.DistillState
import app.otto.voice.IssueState
import app.otto.voice.MemoryEdits
import app.otto.voice.MemoryId
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryPage
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.Remembered
import app.otto.voice.UnreadCall
import kotlin.time.Instant

@Composable
fun MemoryRoute(memory: MemoryEdits, remembers: Boolean, carNames: Map<CarId, String>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val shelf by memory.shelf.collectAsStateWithLifecycle()
    val failed by memory.failed.collectAsStateWithLifecycle()
    val undo by memory.undo.collectAsStateWithLifecycle()
    Box(modifier) {
        MemoryScreen(shelf, remembers, carNames, failed, memory::forget, memory::forgetEverything, onBack, Modifier.fillMaxSize())
        undo?.let { shown ->
            DisposableEffect(shown) { onDispose { memory.undoGone(shown) } }
            UndoToast(
                stringResource(R.string.memory_forgotten),
                stringResource(R.string.undo),
                key = shown.id,
                shownFor = MemoryEdits.UNDO_SHOWN_FOR,
                onUndo = { memory.undo(shown) },
                onGone = { memory.undoGone(shown) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
fun MemoryScreen(
    shelf: MemoryShelf,
    remembers: Boolean,
    carNames: Map<CarId, String>,
    failed: Boolean,
    onForget: (MemoryItem) -> Unit,
    onForgetEverything: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack) {
            Text(stringResource(R.string.memory_open), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            if (!remembers) item { Note(stringResource(R.string.memory_off), stringResource(R.string.memory_off_line)) }
            if (failed) item { NotChanged() }
            when (shelf) {
                MemoryShelf.Loading -> Unit
                MemoryShelf.Unreadable -> {
                    item { Note(stringResource(R.string.memory_unreadable)) }
                    item { ForgetEverythingButton { asking = true } }
                }
                is MemoryShelf.Kept -> kept(shelf.store, carNames, onForget, onAskForgetEverything = { asking = true })
            }
        }
    }
    if (asking) {
        DeleteSheet(
            title = stringResource(R.string.forget_everything_title),
            body = stringResource(R.string.forget_everything_body),
            onDelete = {
                asking = false
                onForgetEverything()
            },
            onDismiss = { asking = false },
            action = stringResource(R.string.forget),
        )
    }
}

private fun LazyListScope.kept(store: MemoryStore, carNames: Map<CarId, String>, onForget: (MemoryItem) -> Unit, onAskForgetEverything: () -> Unit) {
    val page = MemoryPage.of(store)
    if (page.empty) {
        item { Note(stringResource(R.string.memory_none), stringResource(R.string.memory_none_line)) }
        return
    }
    if (page.aboutYou.isNotEmpty()) {
        item { Heading(stringResource(R.string.memory_about_you)) }
        items(page.aboutYou, key = { it.id.value }) { LearnedRow(it, onForget) }
    }
    page.cars.forEach { (car, kept) ->
        item { Heading(carNames[car] ?: stringResource(R.string.memory_other_car)) }
        items(kept, key = { it.id.value }) { LearnedRow(it, onForget) }
    }
    if (page.notes.isNotEmpty()) {
        item { Heading(stringResource(R.string.memory_call_notes)) }
        items(page.notes, key = { "note-${it.call.toEpochMilliseconds()}" }) { NoteRow(it, carNames, onForget) }
    }
    if (page.unread.isNotEmpty()) {
        item { Heading(stringResource(R.string.memory_not_taken)) }
        items(page.unread, key = { "unread-${it.call.toEpochMilliseconds()}" }) { UnreadRow(it) }
    }
    item { ForgetEverythingButton(onAskForgetEverything) }
}

@Composable
private fun LearnedRow(memory: Remembered, onForget: (MemoryItem) -> Unit) {
    val tag = (memory as? Remembered.OpenIssue)?.state?.let { if (it == IssueState.Open) R.string.memory_issue_open else R.string.memory_issue_closed }
    MemoryRow(text = memory.text, label = tag?.let { stringResource(it) }, onForget = { onForget(MemoryItem.Learned(memory.id)) })
}

@Composable
private fun NoteRow(note: CallNote, carNames: Map<CarId, String>, onForget: (MemoryItem) -> Unit) {
    val label = listOfNotNull(callStart(note.call), note.car?.let(carNames::get)).joinToString(PARTS_APART)
    MemoryRow(text = note.text, label = label, onForget = { onForget(MemoryItem.Note(note.call)) })
}

@Composable
private fun UnreadRow(unread: UnreadCall) {
    val words = if (unread.waiting) R.string.memory_unread_waiting else R.string.memory_unread_failed
    Text(
        stringResource(words, callStart(unread.call)),
        modifier = Modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.row),
        style = OttoTheme.type.lead,
        color = OttoTheme.colors.ink,
    )
}

@Composable
private fun Heading(text: String) {
    Column(Modifier.padding(horizontal = OttoSpace.gutter).padding(top = OttoSpace.section, bottom = OttoSpace.near)) {
        SectionTitle(text)
    }
}

@Composable
private fun NotChanged() {
    Text(
        stringResource(R.string.memory_not_changed),
        modifier = Modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.row).semantics { liveRegion = LiveRegionMode.Polite },
        style = OttoTheme.type.strong,
        color = OttoTheme.colors.ink,
    )
}

@Composable
private fun ForgetEverythingButton(onClick: () -> Unit) {
    QuietButton(stringResource(R.string.forget_everything), onClick, Modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.row))
}

@PreviewLightDark
@Composable
private fun MemoryPreview() {
    val call = Instant.parse("2026-12-12T09:00:00Z")
    val gti = CarId("gti")
    OttoTheme {
        MemoryScreen(
            MemoryShelf.Kept(
                MemoryStore(
                    memories = listOf(
                        Remembered.AboutUser(MemoryId("1"), "Drives the highway to work", call, setOf(call)),
                        Remembered.OpenIssue(MemoryId("2"), "Shakes above 60 mph", call, setOf(call), gti, IssueState.Open),
                    ),
                    notes = listOf(CallNote(call, gti, "Asked about a shake at speed")),
                    ledger = mapOf(call to DistillState.Done),
                ),
            ),
            remembers = true,
            carNames = mapOf(gti to "Daily driver"),
            failed = false,
            onForget = {},
            onForgetEverything = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
