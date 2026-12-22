import SwiftUI

enum HistoryShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "share-history": AnyView(screen(car, SharedHistory.Shows()))
        case "share-history-all": AnyView(screen(car, everything))
        case "share-history-none": AnyView(screen(GarageShot.cars[1], SharedHistory.Shows(), history: { _ in .empty }))
        case "share-history-pdf": AnyView(FirstPdfPage(write: sealedPage))
        default: nil
        }
    }

    private static func screen(
        _ car: GarageShown.Car,
        _ shows: SharedHistory.Shows,
        history: @escaping (SharedHistory.Shows) -> SharedHistory = history
    ) -> ShareHistoryScreen {
        let file = FileManager.default.temporaryDirectory.appendingPathComponent("history-shot")
        let sharing = HistorySharing(pdf: { _, _ in MadeFile(url: file, unsealed: false) }, spreadsheet: { _, _ in file })
        return ShareHistoryScreen(car: car, distanceSymbol: "mi", history: history, sharing: sharing, onGive: {}, onBack: {}, startsShowing: shows)
    }

    private static func sealedPage(to url: URL) throws {
        var printed = PrintedHistory(car: car, history: history(everything), symbol: "mi", shared: GarageShot.scanned)
        printed.seal = Words.shareSealed("https://example.com/report")
        try HistoryPdf(printed: printed).write(to: url)
    }

    private static let everything = SharedHistory.Shows(vin: true, health: true, details: true)

    private static let car = GarageShot.cars[0]

    private static func history(_ shows: SharedHistory.Shows) -> SharedHistory {
        let leftOut: [SharedHistory.LeftOut?] = [shows.vin ? nil : .vin, shows.health ? nil : .health, shows.details ? nil : .details]
        return SharedHistory(
            vin: shows.vin ? .shown(car.vin ?? "", readFromCar: true) : .hidden,
            odometer: SharedScan.Odometer(distance: 93_342, source: .car, read: GarageShot.scanned),
            scans: SharedHistory.SavedScans(count: 3, first: GarageShot.scanned.addingTimeInterval(-10 * 86_400)),
            health: shows.health ? .troubled : nil,
            table: Logbook.Table(lines: lines(shows), showsCost: shows.details),
            leftOut: leftOut.compactMap { $0 }
        )
    }

    private static func lines(_ shows: SharedHistory.Shows) -> [Logbook.Line] {
        car.maintenance.logbook.all.lines.compactMap { line in
            switch line {
            case .year: line
            case let .service(entry): .service(shows.details ? entry : withoutDetails(entry))
            case .codes, .clear: shows.health ? line : nil
            }
        }
    }

    private static func withoutDetails(_ entry: LoggedService) -> LoggedService {
        var shared = entry
        shared.details = LoggedService.Details()
        return shared
    }
}
