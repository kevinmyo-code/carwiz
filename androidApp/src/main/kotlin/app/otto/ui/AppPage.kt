package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.otto.garage.SavedCar
import app.otto.garage.hasVinOf
import app.otto.garage.lamp
import app.otto.garage.readTypedVin
import app.otto.model.CarId

@Composable
fun AppPage(route: Route, view: AppView, actions: AppActions, models: AppModels, modifier: Modifier = Modifier) {
    val go = actions.onGo
    val back = { go(route.back ?: Route.Home) }
    when (route) {
        Route.Home -> HomeOrFirstRun(view, actions, models, modifier)
        Route.Garage -> GaragePage(view, actions, models, back, modifier)
        Route.Settings -> SettingsPage(view, actions, models, back, modifier)
        Route.Notices -> NoticesScreen(onBack = back, modifier = modifier)
        Route.Memory -> MemoryRoute(
            models.memory.edits,
            view.choices.remembers,
            view.synced,
            view.garage.cars.associate { it.id to it.name },
            view.garage.userName,
            onName = models.garage::name,
            onBack = back,
            modifier = modifier,
        )
        Route.Adapter -> AdapterScreen(
            link = view.link,
            held = view.held,
            scan = view.scan,
            actions = actions.adapter,
            onForget = models.garage::disconnect,
            onBack = back,
            modifier = modifier,
            car = view.garage.ownCar?.let(view.garage::car),
        )
        Route.PastCalls -> PastCallsScreen(
            view.pastCalls,
            view.synced,
            onOpen = { go(Route.Transcript(it.started)) },
            onDeleteAll = models.history::deleteAll,
            onBack = back,
            modifier = modifier,
        )
        is Route.Transcript -> view.pastCalls.call(route.started)?.let { call ->
            TranscriptScreen(
                call = call,
                callLive = view.callLive,
                synced = view.synced,
                onCall = actions.onCall,
                onDelete = {
                    models.history.delete(call)
                    back()
                },
                onBack = back,
                modifier = modifier,
            )
        }
        is Route.AddCar -> AddCarScreen(
            units = view.choices.units,
            onAdd = { models.garage.addByHand(it, view.choices.units) },
            vinInGarage = view.garage::hasVinOf,
            onBack = back,
            modifier = modifier,
        )
        is Route.LiveData -> LiveDataRoute(models.garage, view.choices.units, onBack = back, modifier = modifier)
        is Route.DriveHistory -> DriveHistoryRoute(car = route.car, open = models.driveHistory::open, units = view.choices.units, onBack = back, modifier = modifier)
        is Route.Car -> view.ForCar(route.id) { CarPage(it, view, actions, models, back, modifier) }
        is Route.Codes -> view.ForCar(route.car) { car ->
            CodesRoute(
                car = car,
                picked = view.garage.ownCar == car.id,
                open = models.garage::codesPage,
                start = view.codesStart,
                onStarted = actions.onCodesStarted,
                onOpenCode = { go(Route.FreezeFrame(car.id, it)) },
                onShare = { go(Route.ShareScan(Route.Codes(car.id))) },
                onBack = back,
                modifier = modifier,
            )
        }
        is Route.HealthHistory -> view.ForCar(route.car) { car ->
            HealthHistoryRoute(
                car = car,
                callLive = view.callLive,
                onCall = { actions.onCallAbout(car.id) },
                onShare = { go(Route.ShareHistory(route)) },
                onBack = back,
                modifier = modifier,
            )
        }
        is Route.FreezeFrame -> view.ForCar(route.car) { car ->
            FreezeFrameRoute(
                car = car,
                code = route.code,
                units = view.choices.units,
                trendOf = { models.driveHistory.trend(car, route.code, it) },
                onBack = back,
                modifier = modifier,
            )
        }
        is Route.CarPage -> view.ForCar(route.car) { car ->
            CarPageRoute(
                route,
                car,
                view.choices.units,
                view.synced,
                rememberLogbookActions(models.garage, car.id),
                rememberGiveActions(
                    models.handover.desk,
                    car,
                    onDelete = {
                        go(Route.Home)
                        models.garage.delete(car.id)
                    }.takeUnless { view.callLive },
                ),
                onGo = go,
                modifier = modifier,
                car3d = models.car3d.takeIf { view.trialOpen },
            )
        }
        is Route.TakeCar -> models.handover.desk.run {
            TakeCarScreen(
                view.taking,
                view.choices.units,
                nameOf = { view.garage.car(it)?.name },
                TakeActions(::add.takeUnless { view.callLive }, ::openAgain, ::close),
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun AppView.ForCar(car: CarId, page: @Composable (SavedCar) -> Unit) {
    garage.car(car)?.let { page(it) }
}

@Composable
private fun HomeOrFirstRun(view: AppView, actions: AppActions, models: AppModels, modifier: Modifier) {
    val go = actions.onGo
    val home = view.garage.homeCar()
    if (view.garage.cars.isEmpty() && home != HomeCar.Another) {
        FirstRunScreen(
            onCall = actions.onCall,
            onChat = actions.onChat,
            onGarage = { go(Route.Garage) },
            onSettings = { go(Route.Settings) },
            modifier = modifier,
        )
    } else {
        HomeScreen(
            cars = view.garage.cars,
            car = home,
            units = view.choices.units,
            callLive = view.callLive,
            picks = CarPicks(onPick = models.garage::select, onAnotherCar = models.garage::selectAnotherCar, onAddCar = { go(Route.AddCar(Route.Home)) }),
            adapter = view.link.lamp,
            rateAsk = view.rateAsk,
            onRate = models.history::rate,
            onBuildOfferClosed = models.garage::closeBuildOffer,
            onCall = actions.onCall,
            onGo = go,
            onShown = actions.onHomeShown,
            modifier = modifier,
        )
    }
}

@Composable
private fun GaragePage(view: AppView, actions: AppActions, models: AppModels, back: () -> Unit, modifier: Modifier) {
    val go = actions.onGo
    GarageScreen(
        garage = view.garage,
        photos = view.photos,
        link = view.link,
        held = view.held,
        scan = view.scan,
        scanActions = actions.scan,
        callLive = view.callLive,
        synced = view.synced,
        onSelect = models.garage::select,
        onOpen = { go(Route.Car(it)) },
        onAnotherCar = {
            models.garage.selectAnotherCar()
            go(Route.Home)
        },
        onDelete = models.garage::delete,
        onAdd = { go(Route.AddCar()) },
        onShareLog = actions.onShareLog,
        onDisconnect = models.garage::disconnect,
        onOpenAdapter = { go(Route.Adapter) },
        onBack = back,
        modifier = modifier,
        notificationsOff = rememberNotificationsOff(),
    )
}

@Composable
private fun SettingsPage(view: AppView, actions: AppActions, models: AppModels, back: () -> Unit, modifier: Modifier) {
    val go = actions.onGo
    val choose = actions.choose
    SettingsScreen(
        view.choices.appearance,
        choose.appearance,
        view.choices.helpImprove,
        choose.helpImprove,
        view.choices.recallAlerts,
        choose.recallAlerts,
        view.choices.carAlerts,
        choose.carAlerts,
        view.choices.remembers,
        choose.remembers,
        onOpenMemory = { go(Route.Memory) },
        view.pastCalls,
        onPastCalls = { go(Route.PastCalls) },
        view.account,
        remember(models) { models.account.run { AccountActions(::signIn, ::signOut, ::addToThisAccount, DeleteDataActions(::askDelete, ::delete, ::closeDelete)) } },
        view.deleteData,
        remember(models) { models.deleteData.run { DeleteDataActions(::ask, ::delete, ::close) } },
        view.deleteUploads,
        remember(models) { models.deleteUploads.run { DeleteDataActions(::ask, ::delete, ::close) } },
        onReportIssue = models.reportIssue::open,
        onNotices = { go(Route.Notices) },
        onTrialCode = actions.onTrialCode,
        onBack = back,
        modifier = modifier,
    )
}

@Composable
private fun CarPage(car: SavedCar, view: AppView, actions: AppActions, models: AppModels, back: () -> Unit, modifier: Modifier) {
    val go = actions.onGo
    CarDashboard(
        car = car,
        picked = view.garage.ownCar == car.id,
        openIssues = view.openIssues[car.id].orEmpty(),
        photo = view.photos[car.id],
        photoActions = rememberCarPhotoActions(models.garage, car.id),
        units = view.choices.units,
        scan = view.scan,
        scanActions = actions.scan,
        callLive = view.callLive,
        onBack = back,
        onSwitch = { go(Route.Garage) },
        onRename = { models.garage.rename(car.id, it) },
        vinActions = VinActions(read = { view.garage.readTypedVin(car.id, it) }, onType = { models.garage.typeVin(car.id, it) }),
        onMaintenance = { go(Route.Maintenance(car.id)) },
        onCall = { actions.onCallAbout(car.id) },
        onAsk = { actions.ask(car.id, it) },
        onRepairAnswer = { tap, worked -> models.garage.answerRepair(car.id, tap, worked) },
        onHealthHistory = { go(Route.HealthHistory(car.id)) },
        onLiveData = { go(Route.LiveData(car.id)) },
        onDriveHistory = { go(Route.DriveHistory(car.id)) },
        onGuides = { go(Route.RepairGuides(car.id)) },
        onOpenCode = { go(Route.FreezeFrame(car.id, it)) },
        onCodes = { actions.onCodes(car.id, it) },
        onShareScan = { go(Route.ShareScan(Route.Car(car.id))) },
        modifier = modifier,
        onOpen3d = if (view.trialOpen) ({ go(Route.Car3d(car.id)) }) else null,
    )
}
