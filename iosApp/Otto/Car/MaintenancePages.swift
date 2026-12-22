import SwiftUI

enum MaintenancePage {
    case maintenance
    case logbook
    case entry(name: String, untilSaved: String? = nil)
    case intervals
    indirect case share(back: MaintenancePage)
}

struct MaintenancePages: View {
    let car: GarageShown.Car
    let page: MaintenancePage
    @ObservedObject var garage: GarageModel
    let synced: Bool
    let onPage: (MaintenancePage) -> Void
    let onBack: () -> Void

    @State private var editing: LoggedService?

    var body: some View {
        switch page {
        case .maintenance:
            MaintenanceScreen(
                car: car,
                distanceSymbol: garage.distanceSymbol,
                wrongLogbookFields: garage.wrongLogbookFields,
                onLog: { garage.log($0, for: car) },
                odometerCheck: { garage.odometerCheck($0, for: car) },
                onOdometer: { garage.saveOdometer($0, for: car) },
                onLogbook: { onPage(.logbook) },
                onIntervals: { onPage(.intervals) },
                onShare: { onPage(.share(back: .maintenance)) },
                onBack: onBack
            )
        case .logbook:
            logbook
        case .intervals:
            ServiceIntervalsScreen(
                car: car,
                distanceSymbol: garage.distanceSymbol,
                distances: garage.intervalDistances,
                problems: garage.intervalProblems,
                onSave: {
                    garage.saveIntervals($0, for: car)
                    onPage(.maintenance)
                },
                onBack: { onPage(.maintenance) }
            )
        case let .share(back):
            ShareLogbookScreen(
                car: car,
                distanceSymbol: garage.distanceSymbol,
                logbook: { garage.sharedLogbook($0, for: car) },
                pdfFile: garage.pdfFile,
                onBack: { onPage(back) }
            )
        case let .entry(name, untilSaved):
            if let entry = car.maintenance.entry(named: name) ?? untilSaved.flatMap(car.maintenance.entry(named:)) ?? editing, let stored = entry.stored {
                LogbookEntryScreen(
                    car: car,
                    entry: entry,
                    stored: stored,
                    distanceSymbol: garage.distanceSymbol,
                    synced: synced,
                    wrongFields: { garage.wrongLogbookEdit(stored, start: $0, entry: $1) },
                    onEditing: { editing = $0 ? entry : nil },
                    onEdit: { start, entry in
                        if let edited = garage.editEntry(stored, for: car, start: start, entry: entry) {
                            onPage(.entry(name: edited, untilSaved: stored.name))
                        }
                    },
                    onDelete: {
                        garage.deleteEntry(stored, for: car)
                        onPage(.logbook)
                    },
                    onBack: { onPage(.logbook) }
                )
            } else {
                logbook
            }
        }
    }

    private var logbook: some View {
        LogbookScreen(
            car: car,
            distanceSymbol: garage.distanceSymbol,
            wrongLogbookFields: garage.wrongLogbookFields,
            onLog: { garage.log($0, for: car) },
            onOpen: { onPage(.entry(name: $0.name)) },
            onShare: { onPage(.share(back: .logbook)) },
            onBack: { onPage(.maintenance) }
        )
    }
}
