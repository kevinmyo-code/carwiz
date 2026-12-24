import OttoShared
import SwiftUI

struct GarageShotView: View {
    let shot: GarageShot
    var check = CheckShown.start
    var callLive = false

    var body: some View {
        switch shot {
        case let .home(shown, rateAsk, down, sheet):
            ZStack {
                home(shown, rateAsk: rateAsk, down: down, sheet: sheet)
                if let offer = shown.newCar {
                    NewCarSheet(offer: offer, onClaim: { _ in }, onAdd: { _ in }, onJustCheck: {}, onDismiss: {})
                }
            }
        case let .adapter(shown, notificationsOff):
            AdapterScreen(shown: shown, port: PortSpot(view: SampleChecks.shared.port), notificationsOff: notificationsOff, actions: .ignored, onForget: {}, onShareLog: {}, onBack: {})
        case let .aboutCar(car):
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    if let build = car.build {
                        BuildSection(build: build)
                    }
                    CarDetailsSection(car: car, onEditDetails: {}, onRename: {}, onTypeVin: {}, onDelete: {})
                }
                .padding(.horizontal, OttoSpace.edge)
            }
            .background(OttoColors.page.ignoresSafeArea())
        case let .codes(car, step):
            CodesScreen(car: car, step: step, onScan: {}, onClear: {}, onConfirm: {}, onCancel: {}, onOpenCode: { _ in }, onShareScan: {}, onAdapter: {}, onBack: {})
        case let .maintenance(car):
            MaintenanceScreen(car: car, distanceSymbol: "mi", wrongLogbookFields: { _ in [] }, mileageTooHigh: { _ in false }, onLog: { _ in }, odometerCheck: { _ in "Empty" }, onOdometer: { _ in }, onLogbook: {}, onIntervals: {}, onShare: {}, onBack: {})
        case let .intervals(car):
            ServiceIntervalsScreen(car: car, distanceSymbol: "mi", distances: 100...100_000, problems: { _ in [] }, onSave: { _ in }, onBack: {})
        case let .guides(car):
            RepairGuidesScreen(car: car, onOpen: { _ in }, onBack: {})
        case let .guide(car, guide):
            RepairGuideScreen(car: car, guide: guide, onBack: {})
        case let .logbook(car, adding):
            LogbookScreen(car: car, distanceSymbol: "mi", wrongLogbookFields: { _ in [] }, mileageTooHigh: { _ in false }, onLog: { _ in }, onOpen: { _ in }, onShare: {}, onBack: {}, startsAdding: adding)
        case let .logbookEntry(car, asking):
            if let entry = car.maintenance.log.first, let stored = entry.stored {
                LogbookEntryScreen(car: car, entry: entry, stored: stored, distanceSymbol: "mi", synced: true, wrongFields: { _, _ in [] }, mileageTooHigh: { _ in false }, onEditing: { _ in }, onEdit: { _, _ in }, onDelete: {}, onBack: {}, startsAsking: asking)
            }
        case let .addCar(scan):
            AddCarScreen(distanceSymbol: "mi", wrongFields: { _ in [] }, scan: scan, scanActions: .ignored, onAdd: { _ in }, onNotMine: {}, onBack: {})
        case .firstRun:
            FirstRunScreen(callLive: false, onCall: {}, onChat: {}, onAddCar: {}, onSettings: {})
        }
    }

    private func home(_ shown: GarageShown, rateAsk: PastCallsShown.RateAsk?, down: CGFloat, sheet: CarSheet?) -> some View {
        HomeScreen(
            garage: shown,
            home: shown.home,
            check: check,
            checkActions: .ignored,
            callLive: callLive,
            synced: false,
            rateAsk: rateAsk,
            onRate: { _, _ in },
            onBuildOfferClosed: { _ in },
            carActions: { _ in .ignored },
            onCall: {},
            onGo: { _ in },
            place: ScrollPlace(page: shown.cars.first?.id, down: down),
            startsWith: sheet
        )
    }
}
