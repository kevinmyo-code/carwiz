import SwiftUI

struct LogbookEntryScreen: View {
    enum Asking {
        case nothing
        case edit
        case delete
    }

    let car: GarageShown.Car
    let entry: LoggedService
    let stored: LoggedService.Stored
    let distanceSymbol: String
    let wrongFields: (_ start: LogbookEntry, _ entry: LogbookEntry) -> Set<String>
    let onEdit: (_ start: LogbookEntry, _ entry: LogbookEntry) -> Void
    let onDelete: () -> Void
    let onBack: () -> Void
    var startsAsking = Asking.nothing
    @State private var asking = Asking.nothing

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(CarLogWords.work(entry.work), line: car.name)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        tiles
                        if let doneBy = entry.details.doneBy {
                            detail(LogbookWords.doneBy, doneBy)
                        }
                        if let note = entry.details.note {
                            detail(LogbookWords.note, note)
                        }
                        OttoText(MaintenanceWords.added(onCall: stored.addedOnCall), .small, color: OttoColors.muted)
                            .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                        HStack(spacing: OttoSpace.apart) {
                            TonalButton(text: Words.entryEdit) { asking = .edit }
                            TonalButton(text: Words.entryDelete) { asking = .delete }
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            sheet
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear {
            asking = startsAsking
        }
    }

    private var tiles: some View {
        let maybe: [(String, String)?] = [
            (Words.logbookDate, CarLogWords.done(entry.done)),
            entry.distance.map { (Words.logbookMileage, CarLogWords.distance($0, entry.symbol)) },
            entry.details.costCents.map { (LogbookWords.costLabel, LogbookWords.cost($0)) },
        ]
        let shown = maybe.compactMap { $0 }
        let rows = stride(from: 0, to: shown.count, by: 2).map { Array(shown[$0..<min($0 + 2, shown.count)]) }
        return VStack(spacing: OttoSpace.apart) {
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                HStack(alignment: .top, spacing: OttoSpace.apart) {
                    ForEach(Array(row.enumerated()), id: \.offset) { _, tile in
                        Tile(label: tile.0, value: tile.1, valueType: .subtitle, line: nil)
                    }
                }
            }
        }
    }

    private func detail(_ head: String, _ text: String) -> some View {
        Block(head: head) {
            OttoText(text, .body)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    @ViewBuilder
    private var sheet: some View {
        switch asking {
        case .nothing:
            EmptyView()
        case .edit:
            LogbookEntrySheet(
                purpose: .edit(editStart),
                distanceSymbol: distanceSymbol,
                wrongFields: { wrongFields(editStart, $0) },
                onSave: { edited in
                    asking = .nothing
                    onEdit(editStart, edited)
                },
                onDismiss: { asking = .nothing }
            )
        case .delete:
            ConfirmSheet(
                label: Words.logbook,
                title: Words.entryDeleteTitle,
                message: Words.entryDeleteBody,
                action: Words.delete,
                cancel: Words.entryKeep,
                onConfirm: {
                    asking = .nothing
                    onDelete()
                },
                onDismiss: { asking = .nothing }
            )
        }
    }

    private var editStart: LogbookEntry {
        LogbookEntry(
            day: entry.done.day,
            work: .written(CarLogWords.work(entry.work)),
            mileage: entry.distance.map { String($0) } ?? "",
            cost: entry.details.costCents.map(LogbookWords.costField) ?? "",
            doneBy: entry.details.doneBy ?? "",
            note: entry.details.note ?? ""
        )
    }
}
