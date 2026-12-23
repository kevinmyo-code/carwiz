package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.otto.R
import app.otto.model.UserName
import app.otto.theme.OttoTheme
import app.otto.voice.HandMemory
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryStore
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairBudget
import app.otto.voice.TextRefusal

private class AnswerActions(val save: (ProfileAnswer, (HandMemory) -> Unit) -> Unit, val onSaved: () -> Unit, val onRemove: () -> Unit, val onDismiss: () -> Unit)

@Composable
fun AboutYouSheet(row: AboutYou, store: MemoryStore, byHand: MemoryByHand, onForget: (MemoryItem) -> Unit, onClose: () -> Unit) {
    val saved = {
        onClose()
        byHand.onSaved()
    }
    when (val slot = row.slot) {
        null -> NameSheet(
            byHand.name,
            onName = {
                byHand.onName(it)
                saved()
            },
            onDismiss = onClose,
        )
        else -> ProfileSheet(
            row,
            slot,
            store.profile[slot]?.answer,
            AnswerActions(
                byHand.answer,
                saved,
                onRemove = {
                    onClose()
                    onForget(MemoryItem.Profile(slot))
                },
                onClose,
            ),
        )
    }
}

@Composable
private fun NameSheet(current: UserName, onName: (UserName) -> Unit, onDismiss: () -> Unit) {
    val known = (current as? UserName.Known)?.text
    var text by rememberSaveable { mutableStateOf(known.orEmpty()) }
    val typed = UserName.typed(text)
    AnswerSheet(
        stringResource(AboutYou.Name.label),
        onSave = typed?.let { { onName(it) } },
        onRemove = known?.let { { onName(UserName.Declined) } },
        onDismiss,
    ) {
        Field(
            text,
            { text = it },
            label = stringResource(R.string.about_you_name),
            isError = typed == null,
            help = stringResource(if (typed == null) R.string.about_you_name_wrong else R.string.about_you_name_help),
            keyboardOptions = WORDS,
        )
    }
}

@Composable
private fun ProfileSheet(row: AboutYou, slot: ProfileSlot, current: ProfileAnswer?, actions: AnswerActions) = when (slot) {
    ProfileSlot.RepairBudget -> BudgetSheet(row, current as? RepairBudget, actions)
    ProfileSlot.PreferredShop -> ShopSheet(row, current as? PreferredShop, actions)
    ProfileSlot.HandsOn, ProfileSlot.Tools, ProfileSlot.AnswerStyle, ProfileSlot.FixPreference -> ChoicesSheet(row, slot, current, actions)
}

@Composable
private fun ChoicesSheet(row: AboutYou, slot: ProfileSlot, current: ProfileAnswer?, actions: AnswerActions) {
    var picked by rememberSaveable { mutableStateOf(current as? ProfileChoice) }
    HeldAnswerSheet(row, picked, current, actions) {
        Column(Modifier.selectableGroup()) {
            Ruled(slot.choices) { choice -> ChoiceRow(choice.shown, about = null, selected = choice == picked, onClick = { picked = choice }) }
        }
    }
}

@Composable
private fun BudgetSheet(row: AboutYou, current: RepairBudget?, actions: AnswerActions) {
    var text by rememberSaveable { mutableStateOf(current?.amount?.toString().orEmpty()) }
    val typed = RepairBudget.typed(text)
    val wrong = typed == null && text.isNotBlank()
    HeldAnswerSheet(row, typed, current, actions) {
        Field(
            text,
            { text = it },
            label = stringResource(R.string.about_you_budget_field),
            isError = wrong,
            help = if (wrong) stringResource(R.string.about_you_budget_wrong) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

@Composable
private fun ShopSheet(row: AboutYou, current: PreferredShop?, actions: AnswerActions) {
    var name by rememberSaveable { mutableStateOf(current?.name.orEmpty()) }
    var place by rememberSaveable { mutableStateOf(current?.place.orEmpty()) }
    HeldAnswerSheet(row, PreferredShop.typed(name, place), current, actions) {
        Field(name, { name = it }, label = stringResource(R.string.about_you_shop_name), keyboardOptions = WORDS)
        Field(place, { place = it }, label = stringResource(R.string.about_you_shop_place), keyboardOptions = WORDS)
    }
}

@Composable
private fun HeldAnswerSheet(row: AboutYou, answer: ProfileAnswer?, current: ProfileAnswer?, actions: AnswerActions, content: @Composable () -> Unit) {
    var notSaved by remember(answer) { mutableStateOf<HandMemory?>(null) }
    AnswerSheet(
        stringResource(row.label),
        onSave = answer?.let { { actions.save(it) { end -> if (end == HandMemory.Saved) actions.onSaved() else notSaved = end } } },
        onRemove = actions.onRemove.takeIf { current != null },
        actions.onDismiss,
    ) {
        content()
        notSaved?.let { NotSavedLine(it) }
    }
}

@Composable
private fun AnswerSheet(title: String, onSave: (() -> Unit)?, onRemove: (() -> Unit)?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Sheet(
        title = title,
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.save), { onSave?.invoke() }, Modifier.weight(1f), enabled = onSave != null)
        },
    ) {
        content()
        onRemove?.let { QuietButton(stringResource(R.string.about_you_remove), it, Modifier.wordsAtStart()) }
    }
}

@Composable
fun NotSavedLine(end: HandMemory) {
    Text(
        stringResource(notSavedWords(end) ?: return),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = OttoTheme.type.strong,
        color = OttoTheme.colors.ink,
    )
}

@StringRes
private fun notSavedWords(end: HandMemory): Int? = when (end) {
    HandMemory.Saved -> null
    HandMemory.Failed -> R.string.remember_failed
    is HandMemory.Refused -> when (end.why) {
        TextRefusal.Blank -> null
        TextRefusal.TooLong -> R.string.remember_too_long
        TextRefusal.LongNumber -> R.string.remember_long_number
        TextRefusal.Vin -> R.string.remember_vin
        TextRefusal.MacAddress -> R.string.remember_mac_address
        TextRefusal.Duplicate -> R.string.remember_duplicate
    }
}

private val WORDS = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
