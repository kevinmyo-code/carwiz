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
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.ProfileTrait
import app.otto.voice.Remembered
import app.otto.voice.UnreadCall
import kotlin.time.Instant

@Composable
fun MemoryRoute(memory: MemoryEdits, remembers: Boolean, synced: Boolean, carNames: Map<CarId, String>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val shelf by memory.shelf.collectAsStateWithLifecycle()
    val failed by memory.failed.collectAsStateWithLifecycle()
    val undo by memory.undo.collectAsStateWithLifecycle()
    Box(modifier) {
        MemoryScreen(shelf, remembers, synced, carNames, failed, memory::forget, memory::forgetEverything, onBack, Modifier.fillMaxSize())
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
    synced: Boolean,
    carNames: Map<CarId, String>,
    failed: Boolean,
    onForget: (MemoryItem) -> Unit,
    onForgetEverything: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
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
                    is MemoryShelf.Kept -> kept(shelf.store, carNames, onForget, onAskForgetEverything = { asking = true })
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
}

private fun LazyListScope.kept(store: MemoryStore, carNames: Map<CarId, String>, onForget: (MemoryItem) -> Unit, onAskForgetEverything: () -> Unit) {
    val page = MemoryPage.of(store)
    if (page.empty) {
        item { Note(stringResource(R.string.memory_none), stringResource(R.string.memory_none_line)) }
        return
    }
    val blocks = Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.apart)
    if (page.profile.isNotEmpty()) {
        item(key = "profile") {
            ListBlock(blocks, head = stringResource(R.string.memory_profile)) { Ruled(page.profile) { ProfileRow(it, onForget) } }
        }
    }
    if (page.aboutYou.isNotEmpty()) {
        item(key = "about-you") {
            ListBlock(blocks, head = stringResource(R.string.memory_about_you)) { Ruled(page.aboutYou) { LearnedRow(it, onForget) } }
        }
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
private fun ProfileRow(trait: ProfileTrait, onForget: (MemoryItem) -> Unit) {
    val slot = trait.answer.slot
    MemoryRow(text = trait.answer.shown, label = stringResource(slotLabel(slot)), onForget = { onForget(MemoryItem.Profile(slot)) })
}

private fun slotLabel(slot: ProfileSlot): Int = when (slot) {
    ProfileSlot.HandsOn -> R.string.memory_profile_hands_on
    ProfileSlot.Tools -> R.string.memory_profile_tools
    ProfileSlot.AnswerStyle -> R.string.memory_profile_answers
    ProfileSlot.FixPreference -> R.string.memory_profile_repairs
    ProfileSlot.RepairBudget -> R.string.memory_profile_budget
    ProfileSlot.PreferredShop -> R.string.memory_profile_shop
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
            failed = false,
            onForget = {},
            onForgetEverything = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
