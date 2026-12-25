import SwiftUI

struct MaintenanceScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let wrongLogbookFields: (LogbookEntry) -> Set<String>
    let mileageTooHigh: (String) -> Bool
    let onLog: (LogbookEntry) -> Void
    let odometerCheck: (String) -> String
    let onOdometer: (String) -> Void
    let onLogbook: () -> Void
    let onIntervals: () -> Void
    let onShare: () -> Void
    let onBack: () -> Void
    @State private var sheet: LogbookEntrySheet.Purpose?
    @State private var reading = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(Words.maintenance, line: car.name)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        summary
                        OdometerBlock(odometer: car.about.odometer, outvoted: car.about.outvoted, notReported: car.about.reportsNoOdometer) { reading = true }
                        upcoming
                        Block(spacing: 0) {
                            OpenPageRow(name: Words.logbook, line: MaintenanceWords.entries(car.maintenance.logbook.rowCount), ruled: false, action: onLogbook)
                            OpenPageRow(name: MaintenanceWords.intervals, line: MaintenanceWords.intervalsLine, ruled: true, action: onIntervals)
                            OpenPageRow(name: Words.shareHistory, line: Words.shareHistoryLine, ruled: true, action: onShare)
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if reading {
                OdometerSheet(
                    last: car.about.lastRead,
                    distanceSymbol: distanceSymbol,
                    check: odometerCheck,
                    onSave: { typed in
                        reading = false
                        onOdometer(typed)
                    },
                    onDismiss: { reading = false }
                )
            }
            if let purpose = sheet {
                LogbookEntrySheet(
                    purpose: purpose,
                    distanceSymbol: distanceSymbol,
                    wrongFields: wrongLogbookFields,
                    mileageTooHigh: mileageTooHigh,
                    onSave: { entry in
                        sheet = nil
                        onLog(entry)
                    },
                    onDismiss: { sheet = nil },
                    problems: car.maintenance.fixProblems
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var summary: some View {
        let shown = car.maintenance.summary
        return StatusBlock(
            tone: MaintenanceWords.needsAttention(shown) ? .alert : .plain,
            icon: nil,
            word: MaintenanceWords.word(shown),
            line: MaintenanceWords.next(shown)
        )
        .accessibilityElement(children: .combine)
    }

    private var upcoming: some View {
        Block(head: Words.maintenanceUpcoming, spacing: 0) {
            ForEach(Array(car.maintenance.due.enumerated()), id: \.element.id) { index, item in
                DueRow(due: item, ruled: index > 0, tick: tick(item.item))
            }
            ForEach(Array(car.maintenance.noRecord.enumerated()), id: \.element) { index, item in
                DueRow(noRecord: item, ruled: index > 0 || !car.maintenance.due.isEmpty, tick: tick(item))
            }
            TonalButton(text: MaintenanceWords.addEntry) { sheet = .add }
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.tight)
        }
    }

    private func tick(_ item: String) -> DueTick {
        DueTick(ticked: ticked == item) {
            sheet = .serviceDone(item: item, mileage: car.maintenance.mileageNow)
        }
    }

    private var ticked: String? {
        guard case let .serviceDone(item, _) = sheet else { return nil }
        return item
    }
}
