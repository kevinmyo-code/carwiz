import Foundation
import OttoShared

struct SharedLogbook {
    struct Shows {
        var vin = false
        var details = false
        var codes = false
    }

    let vin: String?
    let distance: Int?
    let entries: Int
    let table: Logbook.Table

    static let empty = SharedLogbook(vin: nil, distance: nil, entries: 0, table: .empty)

    var rows: [Logbook.Line] {
        table.lines.filter { !$0.isYear }
    }
}

extension SharedLogbook {
    init(view: SharedLogbookView) {
        self.init(vin: view.vin, distance: view.distance.map { Int($0.intValue) }, entries: Int(view.entries), table: Logbook.Table(view: view.table))
    }
}

extension Logbook.Line {
    var distance: Int? {
        switch self {
        case .year: nil
        case let .service(entry): entry.distance
        case let .codes(row), let .clear(row, _): row.distance
        }
    }
}
