import SwiftUI

struct LogbookScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let wrongLogbookFields: (LogbookEntry) -> Set<String>
    let mileageTooHigh: (String) -> Bool
    let onLog: (LogbookEntry) -> Void
    let onOpen: (LoggedService.Stored) -> Void
    let onShare: () -> Void
    let onBack: () -> Void
    var startsAdding = false
    @State private var adding = false
    @State private var filter = Logbook.Filter.all

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                    TonalButton(text: ShareHistoryWords.share, wide: false, action: onShare)
                }
                ScreenTitle(Words.logbook, line: LogbookWords.titleLine(car.name, entries: car.maintenance.logbook.rowCount))
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        if !logbook.all.lines.isEmpty {
                            filters
                        }
                        rows
                        SolidButton(text: MaintenanceWords.addEntry) { adding = true }
                        OttoText(LogbookWords.hint, .small, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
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
                    mileageTooHigh: mileageTooHigh,
                    onSave: { entry in
                        adding = false
                        onLog(entry)
                    },
                    onDismiss: { adding = false },
                    problems: car.maintenance.fixProblems
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear {
            adding = startsAdding
        }
    }

    private var logbook: Logbook {
        car.maintenance.logbook
    }

    private var filters: some View {
        HStack(spacing: OttoSpace.near) {
            ForEach(Logbook.Filter.allCases, id: \.self) { part in
                Button { filter = part } label: {
                    Chip(text: LogbookWords.filter(part), tone: part == filter ? .selected : .neutral)
                        .frame(minHeight: OttoSize.touch)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(part == filter ? .isSelected : [])
            }
        }
        .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
    }

    @ViewBuilder
    private var rows: some View {
        let table = logbook.table(filter)
        if table.lines.isEmpty {
            OttoText(LogbookWords.nothingShown(logbook.all.lines.isEmpty ? .all : filter), .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
        } else {
            LogbookTableBlock(table: table, onOpen: onOpen)
        }
    }
}
