import OttoShared
import SwiftUI

struct CarScreen: View {
    let car: GarageShown.Car
    let scan: GarageShown.Scan
    let scanActions: ScanActions
    let callLive: Bool
    let onRename: (String) -> Void
    let vinCheck: (String) -> String
    let onTypeVin: (String) -> Void
    let onMaintenance: () -> Void
    let onPhoto: (PhotoPick) -> Void
    let onRemovePhoto: () -> Void
    let onCall: () -> Void
    let onAsk: (CallAsk) -> Void
    let onRepairAnswer: (RepairAsk, RepairWorked) -> Void
    let onLiveData: () -> Void
    let onSwitch: () -> Void
    let onDriveHistory: () -> Void
    let onGuides: () -> Void
    let onOpenCode: (CarCodes.Row) -> Void
    let onCodes: () -> Void
    let onBack: () -> Void
    var startsTypingVin = false
    @State private var renaming = false
    @State private var typingVin = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    CarTitle(car: car)
                    TonalButton(text: Words.switchCar, wide: false, action: onSwitch)
                        .padding(.leading, OttoSpace.near)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        CarStatusBlock(facts: CarFacts(car: car))
                            .accessibilityElement(children: .combine)
                        if !car.missing.isEmpty {
                            MissingDetailsMarker(missing: car.missing)
                        }
                        if let ask = car.repairAsk {
                            RepairCard(ask: ask) { onRepairAnswer(ask, $0) }
                        }
                        OttosTakeSection(take: car.take, onAsk: callLive ? nil : onAsk)
                        CodesSection(codes: car.codes, onOpen: onOpenCode)
                        CodesEntry(onOpen: onCodes)
                        if let bmw = car.codes?.bmw {
                            BmwCodesSection(codes: bmw)
                        }
                        if !car.history.isEmpty {
                            HistorySection(history: car.history)
                        }
                        MaintenanceSection(maintenance: car.maintenance, odometer: car.about.odometer, onOpen: onMaintenance)
                        LiveDataEntry(onOpen: onLiveData)
                        DriveHistoryRow(onOpen: onDriveHistory)
                        RepairGuidesRow(guides: car.guides.count, onOpen: onGuides)
                        if let scan = car.lastScan {
                            ReadingsSection(scan: scan)
                        }
                        if let build = car.build {
                            BuildSection(build: build)
                        }
                        CarDetailsSection(car: car, onPhoto: onPhoto, onRemovePhoto: onRemovePhoto, onRename: { renaming = true }, onTypeVin: { typingVin = true })
                        ScanPanel(scan: scan, actions: scanActions)
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
                CallPill(callLive: callLive, about: CallWords.about(car.name), action: onCall)
            }
            if renaming {
                RenameSheet(
                    current: car.name,
                    onRename: { name in
                        renaming = false
                        onRename(name)
                    },
                    onDismiss: { renaming = false }
                )
            }
            if typingVin && car.vinChangeable {
                VinSheet(
                    current: car.vin,
                    check: vinCheck,
                    onSave: { typed in
                        typingVin = false
                        onTypeVin(typed)
                    },
                    onDismiss: { typingVin = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear {
            typingVin = startsTypingVin
        }
    }
}

private struct CarTitle: View {
    let car: GarageShown.Car

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(car.name, .title)
                .lineLimit(1)
                .truncationMode(.tail)
                .accessibilityAddTraits(.isHeader)
            OttoText(car.vin ?? Words.vinUnknown, .small, color: OttoColors.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct LiveDataEntry: View {
    let onOpen: () -> Void

    var body: some View {
        Block {
            ListRow(action: onOpen) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(LiveWords.title, .heading)
                    OttoText(LiveWords.about, .small, color: OttoColors.muted)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
    }
}

private struct CodesEntry: View {
    let onOpen: () -> Void

    var body: some View {
        Block {
            ListRow(action: onOpen) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(Words.codesEntry, .heading)
                    OttoText(Words.codesEntryAbout, .small, color: OttoColors.muted)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
    }
}

private struct RepairGuidesRow: View {
    let guides: Int
    let onOpen: () -> Void

    var body: some View {
        Block {
            ListRow(action: onOpen) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(RepairGuideWords.title, .heading)
                    OttoText(guides == 0 ? RepairGuideWords.none : RepairGuideWords.count(guides), .small, color: OttoColors.muted)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
    }
}

private struct DriveHistoryRow: View {
    let onOpen: () -> Void

    var body: some View {
        Block(spacing: 0) {
            ListRow(action: onOpen) {
                OttoText(DriveWords.title, .heading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
    }
}
