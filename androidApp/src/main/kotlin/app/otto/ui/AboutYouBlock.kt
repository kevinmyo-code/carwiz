package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.UserName
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileSlot

enum class AboutYou(@StringRes val label: Int, val slot: ProfileSlot?) {
    Name(R.string.about_you_name, null),
    HandsOn(R.string.memory_profile_hands_on, ProfileSlot.HandsOn),
    Tools(R.string.memory_profile_tools, ProfileSlot.Tools),
    Answers(R.string.memory_profile_answers, ProfileSlot.AnswerStyle),
    Repairs(R.string.memory_profile_repairs, ProfileSlot.FixPreference),
    Budget(R.string.memory_profile_budget, ProfileSlot.RepairBudget),
    Shop(R.string.memory_profile_shop, ProfileSlot.PreferredShop),
}

@Composable
fun AboutYouBlock(name: UserName, answers: Map<ProfileSlot, ProfileAnswer>, onOpen: (AboutYou) -> Unit, modifier: Modifier = Modifier, learned: @Composable () -> Unit) {
    ListBlock(modifier, head = stringResource(R.string.memory_about_you)) {
        Ruled(AboutYou.entries) { row ->
            val answer = if (row.slot == null) (name as? UserName.Known)?.text else answers[row.slot]?.shown
            OpenRow(stringResource(row.label), answer ?: stringResource(R.string.about_you_not_set), onOpen = { onOpen(row) })
        }
        learned()
    }
}
