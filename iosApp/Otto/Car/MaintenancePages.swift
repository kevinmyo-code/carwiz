import SwiftUI

enum MaintenancePage {
    case maintenance
    case logbook
    case entry(at: Int)
    case intervals
}

struct MaintenancePages: View {
    let car: GarageShown.Car
    let page: MaintenancePage
    @ObservedObject var garage: GarageModel
    let onPage: (MaintenancePage) -> Void
    let onCar: () -> Void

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
                onBack: onCar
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
        case let .entry(at):
            if let entry = car.maintenance.log.first(where: { $0.stored?.at == at }), let stored = entry.stored {
                LogbookEntryScreen(
                    car: car,
                    entry: entry,
                    stored: stored,
                    distanceSymbol: garage.distanceSymbol,
                    wrongFields: { garage.wrongLogbookEdit(stored, start: $0, entry: $1) },
                    onEdit: { garage.editEntry(stored, for: car, start: $0, entry: $1) },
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
            onOpen: { onPage(.entry(at: $0.at)) },
            onBack: { onPage(.maintenance) }
        )
    }
}
