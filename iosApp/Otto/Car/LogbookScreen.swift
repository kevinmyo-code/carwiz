import SwiftUI

struct LogbookScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let wrongLogbookFields: (LogbookEntry) -> Set<String>
    let onLog: (LogbookEntry) -> Void
    let onOpen: (LoggedService.Stored) -> Void
    let onBack: () -> Void
    @State private var adding = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle("Logbook", line: car.name)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        head
                        rows
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if adding {
                LogbookEntrySheet(
                    purpose: .add,
                    distanceSymbol: distanceSymbol,
                    wrongFields: wrongLogbookFields,
                    onSave: { entry in
                        adding = false
                        onLog(entry)
                    },
                    onDismiss: { adding = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var log: [LoggedService] {
        car.maintenance.log
    }

    private var entries: Int {
        log.filter { $0.stored != nil }.count
    }

    private var head: some View {
        VStack(alignment: .leading, spacing: OttoSpace.apart) {
            if entries > 0 {
                OttoText(MaintenanceWords.newestFirst(entries), .small, color: OttoColors.muted)
                    .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
            }
            TonalButton(text: MaintenanceWords.addEntry) { adding = true }
        }
    }

    @ViewBuilder
    private var rows: some View {
        if log.isEmpty {
            Note(text: MaintenanceWords.logbookEmpty, line: nil)
        } else {
            Block(spacing: 0) {
                ForEach(Array(log.enumerated()), id: \.element.id) { index, entry in
                    if let stored = entry.stored {
                        ListRow(ruled: index > 0, action: { onOpen(stored) }) {
                            LogLine(entry: entry)
                            Punched(icon: .next, size: OttoSize.chevron)
                                .foregroundStyle(OttoColors.muted)
                        }
                        .accessibilityElement(children: .combine)
                        .accessibilityAddTraits(.isButton)
                    } else {
                        LogRow(ruled: index > 0) {
                            LogLine(entry: entry)
                        }
                    }
                }
            }
        }
    }
}
