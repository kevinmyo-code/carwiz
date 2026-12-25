import Foundation
import OttoShared

struct Logbook {
    enum Filter: CaseIterable {
        case all
        case service
        case codes
    }

    struct Table {
        let lines: [Line]
        let showsCost: Bool

        static let empty = Table(lines: [], showsCost: false)
    }

    enum Line {
        case year(Int)
        case service(LoggedService)
        case codes(CodeRow)
        case clear(CodeRow, end: ClearEnd)

        var isYear: Bool {
            if case .year = self {
                return true
            }
            return false
        }
    }

    struct CodeRow {
        let at: Date
        let codes: [String]
        let distance: Int?
    }

    enum ClearEnd {
        case cleared
        case cameBack
        case unconfirmed
    }

    let all: Table
    let service: Table
    let codes: Table

    static let empty = Logbook(all: .empty, service: .empty, codes: .empty)

    var rowCount: Int {
        all.lines.filter { !$0.isYear }.count
    }

    func table(_ filter: Filter) -> Table {
        switch filter {
        case .all: all
        case .service: service
        case .codes: codes
        }
    }
}

extension Logbook {
    init(view: LogbookView) {
        self.init(all: Table(view: view.all), service: Table(view: view.service), codes: Table(view: view.codes))
    }
}

extension Logbook.Table {
    init(view: LogbookTableView) {
        self.init(lines: view.lines.enumerated().map { index, line in Logbook.Table.line(line, id: index) }, showsCost: view.showsCost)
    }

    private static func line(_ view: LogbookLineView, id: Int) -> Logbook.Line {
        if let year = view as? LogbookYearView {
            return .year(Int(year.year))
        }
        if let service = view as? LogbookServiceView {
            return .service(LoggedService.of(service.entry, id: id))
        }
        if let found = view as? LogbookCodesView {
            return .codes(Logbook.CodeRow(at: Date(timeIntervalSince1970: found.atSeconds), codes: found.codes, distance: found.distance.map { Int($0.intValue) }))
        }
        guard let clear = view as? LogbookClearView else {
            preconditionFailure("no case for \(view)")
        }
        let row = Logbook.CodeRow(at: Date(timeIntervalSince1970: clear.atSeconds), codes: clear.codes, distance: clear.distance.map { Int($0.intValue) })
        return .clear(row, end: end(clear.end))
    }

    private static func end(_ key: String) -> Logbook.ClearEnd {
        switch key {
        case "Cleared":
            return .cleared
        case "CameBack":
            return .cameBack
        case "Unconfirmed":
            return .unconfirmed
        default:
            preconditionFailure("no clear end \(key)")
        }
    }
}
