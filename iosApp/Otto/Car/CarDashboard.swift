import OttoShared
import SwiftUI

struct CarActions {
    let photo: CarPhotoActions
    let scan: ScanActions
    let vinCheck: (String) -> String
    let onTypeVin: (String) -> Void
    let sheet: BuildSheetActions
    let onRename: (String) -> Void
    let onAsk: (CallAsk) -> Void
    let onRepairAnswer: (RepairAsk, RepairWorked) -> Void
    let onCodes: (CodesStart) -> Void
    let onNotMine: () -> Void
    let onDelete: () -> Void

    static let ignored = CarActions(
        photo: CarPhotoActions(onPick: { _ in }, onRemove: {}, onCameraRefused: {}),
        scan: .ignored,
        vinCheck: { _ in "Empty" },
        onTypeVin: { _ in },
        sheet: .ignored,
        onRename: { _ in },
        onAsk: { _ in },
        onRepairAnswer: { _, _ in },
        onCodes: { _ in },
        onNotMine: {},
        onDelete: {}
    )
}

struct CarDashboard<Asks: View>: View {
    let car: GarageShown.Car
    let hotAt: String?
    let scan: GarageShown.Scan
    let callLive: Bool
    let actions: CarActions
    let onSheet: (CarSheet) -> Void
    let onGo: (AppScreen) -> Void
    @ViewBuilder let asks: Asks

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.apart) {
            CarStage(car: car.name, photo: car.photo, actions: actions.photo)
            glance
            findings
            upkeep
            facts
            ScanPanel(scan: scan, actions: actions.scan)
            if !callLive {
                otherCars
            }
        }
        .padding(.horizontal, OttoSpace.edge)
        .padding(.top, OttoSpace.tight)
        .padding(.bottom, OttoSpace.section)
    }

    @ViewBuilder private var glance: some View {
        if let hotAt {
            StatusBlock(tone: .alert, icon: nil, word: Words.driveAlertHot, line: Words.driveAlertHotText(hotAt))
        }
        CarHealth(car: car)
        if !car.missing.isEmpty {
            MissingDetailsMarker(missing: car.missing, onOpen: editDetails)
        }
        asks
        HomeTiles(tiles: HomeTile.all(for: car), onGo: onGo)
        CodesButtons(onScan: { actions.onCodes(.scan) }, onClear: car.clearable ? { actions.onCodes(.askToClear) } : nil)
    }

    @ViewBuilder private var findings: some View {
        if let ask = car.repairAsk {
            RepairCard(ask: ask) { actions.onRepairAnswer(ask, $0) }
        }
        OttosTakeSection(take: car.take, onAsk: callLive ? nil : actions.onAsk)
        if car.lastScan?.codesCount != 0, let codes = car.codes {
            CodesSection(codes: codes, onOpen: { onGo(.check(car.id, .troubleCode($0.code, fromCodes: false))) })
        }
        if let bmw = car.codes?.bmw {
            BmwCodesSection(codes: bmw)
        }
        if let history = car.healthHistory, history.fillsABlock {
            HealthHistoryBlock(shown: history, onOpen: { onGo(.healthHistory(car.id)) })
        }
        CheckCarBlock(onCheck: { onGo(.check(car.id, $0)) })
    }

    @ViewBuilder private var upkeep: some View {
        if MaintenanceWords.needsAttention(car.maintenance.summary) {
            MaintenanceSection(maintenance: car.maintenance, odometer: car.about.odometer, onOpen: { onGo(.maintenance(car.id, .maintenance)) })
        }
        Block(spacing: 0) {
            OpenPageRow(name: RepairGuideWords.title, line: guides) { onGo(.repairGuides(car.id)) }
            if car.lastScan != nil {
                OpenPageRow(name: Words.shareScan, line: Words.shareScanLine, ruled: true) { onGo(.shareScan(car.id, back: .car(car.id))) }
            }
        }
    }

    @ViewBuilder private var facts: some View {
        if let scan = car.lastScan {
            ReadingsSection(scan: scan)
        }
        if let build = car.build {
            BuildSection(build: build)
        }
        FactoryOptionsSection(options: car.options, onOpen: { onSheet(.options($0)) })
        CarDetailsSection(
            car: car,
            onEditDetails: editDetails,
            onRename: { onSheet(.rename) },
            onTypeVin: { onSheet(.vin) },
            onDelete: callLive ? nil : { onSheet(.delete) }
        )
    }

    private var otherCars: some View {
        Block(spacing: 0) {
            OpenPageRow(name: Words.addCarTitle, line: Words.addCarLine) { onGo(.addCar) }
            OpenPageRow(name: GarageWords.anotherCar, line: GarageWords.anotherCarLine, ruled: true, action: actions.onNotMine)
        }
    }

    private var guides: String {
        car.guides.isEmpty ? RepairGuideWords.none : RepairGuideWords.count(car.guides.count)
    }

    private func editDetails() {
        onGo(.editDetails(car.id, back: .car(car.id)))
    }
}
