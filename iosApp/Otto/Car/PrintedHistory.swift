import Foundation

struct PrintedHistory {
    struct Table {
        let head: String
        let note: String
        let rows: [Logbook.Line]
        let showsCost: Bool
    }

    let label: String
    let model: String
    let facts: [String]
    let leftOut: String?
    let sections: [PrintedScan.Section]
    let table: Table?
    var seal: String?

    var isEmpty: Bool {
        sections.isEmpty && table == nil
    }
}

extension PrintedHistory {
    init(car: GarageShown.Car, history: SharedHistory, symbol: String, shared: Date) {
        let known: [String?] = [
            ShareHistoryWords.vin(history.vin),
            history.odometer.map { ShareScanWords.mileage($0, symbol: symbol) },
            ShareHistoryWords.scans(history.scans),
            history.fromEarlierOwner.map { Words.shareEarlierOwner(CarLogWords.day($0)) },
            Words.shareSharedOn(CarLogWords.day(shared)),
        ]
        self.init(
            label: Words.sharePageLabel,
            model: ShareHistoryWords.model(car),
            facts: known.compactMap { $0 },
            leftOut: ShareHistoryWords.leftOut(history.leftOut),
            sections: history.health.map(PrintedHealth.sections) ?? [],
            table: history.rows.isEmpty ? nil : Table(
                head: Words.shareMaintenanceHead,
                note: Words.shareMaintenanceNote,
                rows: history.rows,
                showsCost: history.table.showsCost
            )
        )
    }
}
