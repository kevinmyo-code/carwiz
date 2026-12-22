package app.otto.ios

import app.otto.graph.ScreenDesk
import app.otto.graph.ScreenHand
import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.AskedPage
import app.otto.voice.AskedScreen
import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk

interface PhoneScreens {
    val covered: Boolean

    fun openHome(): Boolean

    fun openGarage(): Boolean

    fun openAdapter(): Boolean

    fun openSettings(): Boolean

    fun openMemory(): Boolean

    fun openPastCalls(): Boolean

    fun openAddCar(): Boolean

    fun openCar(car: String): Boolean

    fun openCodes(car: String): Boolean

    fun openLiveData(car: String): Boolean

    fun openDriveHistory(car: String): Boolean

    fun openHealthHistory(car: String): Boolean

    fun openMaintenance(car: String): Boolean

    fun openLogbook(car: String): Boolean

    fun openServiceIntervals(car: String): Boolean

    fun openRepairGuides(car: String): Boolean

    fun openCarDetails(car: String): Boolean

    fun openRecalls(car: String): Boolean

    fun openOwnTests(car: String): Boolean

    fun openLeakCheck(car: String): Boolean

    fun openShareScan(car: String): Boolean

    fun openShareLogbook(car: String): Boolean

    fun takePhoto(): Boolean

    fun choosePhoto()

    fun showChat()

    fun findAdapter()
}

class PhoneScreensDesk internal constructor(private val desk: ScreenDesk) {
    private var hand: ScreenHand? = null

    fun attach(screens: PhoneScreens) {
        hand = ScreenHand { screens.perform(it) }.also(desk::attach)
    }

    fun detach() {
        hand?.let(desk::detach)
        hand = null
    }
}

private fun PhoneScreens.perform(ask: ScreenAsk): ScreenAnswer {
    if (covered) return ScreenAnswer.Covered
    when (ask) {
        is ScreenAsk.Open -> return if (open(ask.page)) ScreenAnswer.Done else ScreenAnswer.NothingToShow
        ScreenAsk.TakePhoto -> return if (takePhoto()) ScreenAnswer.Done else ScreenAnswer.NoAppForIt
        ScreenAsk.ChoosePhoto -> choosePhoto()
        ScreenAsk.ShowChat -> showChat()
        ScreenAsk.FindAdapter -> findAdapter()
    }
    return ScreenAnswer.Done
}

private fun PhoneScreens.open(page: AskedPage): Boolean = when (page) {
    AskedScreen.Home -> openHome()
    AskedScreen.Garage -> openGarage()
    AskedScreen.Adapter -> openAdapter()
    AskedScreen.Settings -> openSettings()
    AskedScreen.Memory -> openMemory()
    AskedScreen.PastCalls -> openPastCalls()
    AskedScreen.AddCar -> openAddCar()
    is AskedCarPage -> open(page.screen, page.car.value)
}

private fun PhoneScreens.open(screen: AskedCarScreen, car: String): Boolean = when (screen) {
    AskedCarScreen.Car -> openCar(car)
    AskedCarScreen.Codes -> openCodes(car)
    AskedCarScreen.LiveData -> openLiveData(car)
    AskedCarScreen.DriveHistory -> openDriveHistory(car)
    AskedCarScreen.HealthHistory -> openHealthHistory(car)
    AskedCarScreen.Maintenance -> openMaintenance(car)
    AskedCarScreen.Logbook -> openLogbook(car)
    AskedCarScreen.ServiceIntervals -> openServiceIntervals(car)
    AskedCarScreen.RepairGuides -> openRepairGuides(car)
    AskedCarScreen.CarDetails -> openCarDetails(car)
    AskedCarScreen.Recalls -> openRecalls(car)
    AskedCarScreen.OwnTests -> openOwnTests(car)
    AskedCarScreen.LeakCheck -> openLeakCheck(car)
    AskedCarScreen.ShareScan -> openShareScan(car)
    AskedCarScreen.ShareLogbook -> openShareLogbook(car)
}
