package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.otto.model.UserName
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.CallNote
import app.otto.voice.DistillState
import app.otto.voice.HandMemory
import app.otto.voice.IssueState
import app.otto.voice.MemoryEdits
import app.otto.voice.MemoryId
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryPage
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.ProfileTrait
import app.otto.voice.Remembered
import app.otto.voice.TOAST_SHOWN_FOR
import app.otto.voice.UnreadCall
import kotlin.time.Instant

class MemoryByHand(
    val name: UserName,
    val onName: (UserName) -> Unit,
    val learn: (String, CarId?, (HandMemory) -> Unit) -> Unit,
    val answer: (ProfileAnswer, (HandMemory) -> Unit) -> Unit,
    val onSaved: () -> Unit,
)

@Composable
fun MemoryRoute(
    memory: MemoryEdits,
    remembers: Boolean,
    synced: Boolean,
    carNames: Map<CarId, String>,
    name: UserName,
    onName: (UserName) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shelf by memory.shelf.collectAsStateWithLifecycle()
    val failed by memory.failed.collectAsStateWithLifecycle()
    val undo by memory.undo.collectAsStateWithLifecycle()
    var saves by remember { mutableIntStateOf(0) }
    var savedShown by remember { mutableStateOf<Int?>(null) }
    val byHand = MemoryByHand(
        name,
        onName,
        memory::learn,
        memory::answer,
        onSaved = {
            undo?.let(memory::undoGone)
            savedShown = ++saves
        },
    )
    val forget = { item: MemoryItem ->
        savedShown = null
        memory.forget(item)
    }
    Box(modifier) {
        MemoryScreen(shelf, remembers, synced, carNames, byHand, failed, forget, memory::forgetEverything, onBack, Modifier.fillMaxSize())
        ToastHost(savedShown, Modifier.align(Alignment.BottomCenter)) { shown ->
            Toast(stringResource(R.string.about_you_saved), key = shown, shownFor = TOAST_SHOWN_FOR, onGone = { if (savedShown == shown) savedShown = null })
        }
        undo?.let { shown -> DisposableEffect(shown) { onDispose { memory.undoGone(shown) } } }
        ToastHost(undo, Modifier.align(Alignment.BottomCenter)) { shown ->
            UndoToast(
                stringResource(R.string.memory_forgotten),
                stringResource(R.string.undo),
                key = shown.id,
                shownFor = MemoryEdits.UNDO_SHOWN_FOR,
                onUndo = { memory.undo(shown) },
                onGone = { memory.undoGone(shown) },
            )
        }
    }
}

@Composable
fun MemoryScreen(
    shelf: MemoryShelf,
    remembers: Boolean,
    synced: Boolean,
    carNames: Map<CarId, String>,
    byHand: MemoryByHand,
    failed: Boolean,
    onForget: (MemoryItem) -> Unit,
    onForgetEverything: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    var answering by rememberSaveable { mutableStateOf<AboutYou?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.memory_open))
        LoadRoom(shelf is MemoryShelf.Loading, Modifier.fillMaxWidth().weight(1f), placeholder = Modifier.padding(horizontal = OttoSpace.row, vertical = OttoSpace.apart)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = OttoSpace.section)) {
                if (!remembers) item { Note(stringResource(R.string.memory_off), stringResource(R.string.memory_off_line)) }
                if (failed) item { NotChanged() }
                when (shelf) {
                    MemoryShelf.Loading -> Unit
                    MemoryShelf.Unreadable -> {
                        item { Note(stringResource(R.string.memory_unreadable)) }
                        item { ForgetEverythingButton { asking = true } }
                    }
                    is MemoryShelf.Kept -> kept(shelf.store, carNames, byHand.name, onForget, onAnswer = { answering = it }, onAdd = { adding = true }, onAskForgetEverything = { asking = true })
                }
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
            secondBody = stringResource(R.string.delete_on_all_phones).takeIf { synced },
        )
    }
    if (shelf is MemoryShelf.Kept) answering?.let { AboutYouSheet(it, shelf.store, byHand, onForget, onClose = { answering = null }) }
    if (adding) {
        val close = { adding = false }
        RememberSheet(
            carNames,
            byHand.learn,
            onSaved = {
                close()
                byHand.onSaved()
            },
            onDismiss = close,
        )
    }
}

private fun LazyListScope.kept(
    store: MemoryStore,
    carNames: Map<CarId, String>,
    name: UserName,
    onForget: (MemoryItem) -> Unit,
    onAnswer: (AboutYou) -> Unit,
    onAdd: () -> Unit,
    onAskForgetEverything: () -> Unit,
) {
    val page = MemoryPage.of(store)
    val blocks = Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.apart)
    item(key = "about-you") {
        AboutYouBlock(name, page.profile.associate { it.answer.slot to it.answer }, onAnswer, blocks) {
            page.aboutYou.forEach {
                Rule()
                LearnedRow(it, onForget)
            }
        }
    }
    item(key = "add") { SecondButton(stringResource(R.string.remember_add), onAdd, blocks.fillMaxWidth()) }
    if (page.empty) {
        item { Note(stringResource(R.string.memory_none), stringResource(R.string.memory_none_line)) }
        return
    }
    page.cars.forEach { (car, kept) ->
        item(key = "car-${car.value}") {
            ListBlock(blocks, head = carNames[car] ?: stringResource(R.string.memory_other_car)) { Ruled(kept) { LearnedRow(it, onForget) } }
        }
    }
    if (page.notes.isNotEmpty()) {
        item(key = "notes") {
            ListBlock(blocks, head = stringResource(R.string.memory_call_notes)) { Ruled(page.notes) { NoteRow(it, carNames, onForget) } }
        }
    }
    if (page.unread.isNotEmpty()) {
        item(key = "unread") {
            ListBlock(blocks, head = stringResource(R.string.memory_not_taken)) { Ruled(page.unread) { UnreadRow(it) } }
        }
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
        modifier = Modifier.padding(vertical = OttoSpace.row),
        style = OttoTheme.type.lead,
        color = OttoTheme.colors.ink,
    )
}

@Composable
private fun NotChanged() {
    Text(
        stringResource(R.string.memory_not_changed),
        modifier = Modifier.padding(horizontal = OttoSpace.section, vertical = OttoSpace.row).semantics { liveRegion = LiveRegionMode.Polite },
        style = OttoTheme.type.strong,
        color = OttoTheme.colors.ink,
    )
}

@Composable
private fun ForgetEverythingButton(onClick: () -> Unit) {
    QuietButton(stringResource(R.string.forget_everything), onClick, Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.apart))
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
                    profile = mapOf(ProfileSlot.HandsOn to ProfileTrait(ProfileChoice.DoesRepairs, call)),
                ),
            ),
            remembers = true,
            synced = false,
            carNames = mapOf(gti to "Daily driver"),
            byHand = MemoryByHand(UserName.Known("Sam"), {}, { _, _, _ -> }, { _, _ -> }, {}),
            failed = false,
            onForget = {},
            onForgetEverything = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
