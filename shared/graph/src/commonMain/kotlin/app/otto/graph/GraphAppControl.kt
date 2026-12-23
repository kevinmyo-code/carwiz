package app.otto.graph

import app.otto.garage.CarWatch
import app.otto.garage.Garage
import app.otto.garage.ScanShare
import app.otto.garage.heldAdapter
import app.otto.garage.sharedScan
import app.otto.voice.AppControl
import app.otto.voice.AppSwitch
import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.OttoVoice
import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk
import app.otto.voice.SettingChange
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

internal class GraphAppControl(
    screen: CoroutineScope,
    private val desk: ScreenDesk,
    private val switches: UserSwitches,
    private val garage: () -> Garage?,
    private val watch: CarWatch,
) : AppControl {
    private val onMain: CoroutineContext = screen.coroutineContext.minusKey(Job)

    override suspend fun onScreen(ask: ScreenAsk): ScreenAnswer = withContext(onMain) {
        if (((ask as? ScreenAsk.Open)?.page as? AskedCarPage)?.hasSomethingToShow() == false) ScreenAnswer.NothingToShow else desk.ask(ask)
    }

    override suspend fun change(change: SettingChange) = withContext(onMain) { switches.choose(change) }

    override fun isOn(switch: AppSwitch): Boolean = when (switch) {
        AppSwitch.RecallAlerts -> switches.recallAlerts
        AppSwitch.CarAlerts -> switches.carAlerts
        AppSwitch.HelpImprove -> switches.helpImprove
        AppSwitch.Remembers -> switches.remembers
    }.value

    override fun voice(): OttoVoice = switches.voice.voice.value

    override fun offeredVoices(): List<OttoVoice> = switches.voice.offered

    override fun heldAdapter(): String? = watch.state.value.heldAdapter?.label

    override suspend fun forgetAdapter() = withContext(onMain) { watch.disconnect() }

    private fun AskedCarPage.hasSomethingToShow(): Boolean {
        val saved = garage()?.car(car) ?: return false
        return screen != AskedCarScreen.ShareScan || saved.sharedScan(ScanShare()) != null
    }
}
