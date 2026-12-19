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
                        HStack(alignment: .top, spacing: OttoSpace.apart) {
                            Tile(label: "Date", value: CarLogWords.done(entry.done), valueType: .subtitle, line: nil)
                            if let distance = entry.distance {
                                Tile(label: "Mileage", value: CarLogWords.distance(distance, entry.symbol), valueType: .subtitle, line: nil)
                            }
                        }
                        OttoText(MaintenanceWords.added(onCall: stored.addedOnCall), .small, color: OttoColors.muted)
                            .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                        HStack(spacing: OttoSpace.apart) {
                            TonalButton(text: "Edit entry") { asking = .edit }
                            TonalButton(text: "Delete entry") { asking = .delete }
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
                label: "Logbook",
                title: "Delete this entry?",
                message: "Otto stops counting it when it works out what is due.",
                action: "Delete",
                cancel: "Keep it",
                onConfirm: {
                    asking = .nothing
                    onDelete()
                },
                onDismiss: { asking = .nothing }
            )
        }
    }

    private var editStart: LogbookEntry {
        LogbookEntry(day: entry.done.day, work: CarLogWords.work(entry.work), mileage: entry.distance.map { String($0) } ?? "")
    }
}
