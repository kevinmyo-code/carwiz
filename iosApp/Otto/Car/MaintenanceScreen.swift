import SwiftUI

struct MaintenanceScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let wrongLogbookFields: (LogbookEntry) -> Set<String>
    let onLog: (LogbookEntry) -> Void
    let onLogbook: () -> Void
    let onIntervals: () -> Void
    let onBack: () -> Void
    @State private var sheet: LogbookEntrySheet.Purpose?

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle("Maintenance", line: car.name)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        summary
                        OdometerBlock(odometer: car.about.odometer)
                        upcoming
                        Block(spacing: 0) {
                            OpenRow(name: "Logbook", line: MaintenanceWords.entries(car.maintenance.log.count), ruled: false, action: onLogbook)
                            OpenRow(name: MaintenanceWords.intervals, line: MaintenanceWords.intervalsLine, ruled: true, action: onIntervals)
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if let purpose = sheet {
                LogbookEntrySheet(
                    purpose: purpose,
                    distanceSymbol: distanceSymbol,
                    wrongFields: wrongLogbookFields,
                    onSave: { entry in
                        sheet = nil
                        onLog(entry)
                    },
                    onDismiss: { sheet = nil }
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
        Block(head: "Upcoming service", spacing: 0) {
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

private struct OpenRow: View {
    let name: String
    let line: String
    let ruled: Bool
    let action: () -> Void

    var body: some View {
        ListRow(ruled: ruled, action: action) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(name, .heading)
                OttoText(line, .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
    }
}

private struct OdometerBlock: View {
    let odometer: AboutCar.Odometer?

    var body: some View {
        Block(head: AboutCarWords.odometerLabel, spacing: OttoSpace.lines) {
            if let odometer {
                OttoText(AboutCarWords.odometer(odometer), .title)
                OttoText(MaintenanceWords.odometerSource(odometer), .small, color: OttoColors.muted)
            } else {
                OttoText(MaintenanceWords.odometerUnknown, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .accessibilityElement(children: .combine)
    }
}
