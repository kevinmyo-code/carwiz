import SwiftUI

struct ShareLogbookScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let logbook: (SharedLogbook.Shows) -> SharedLogbook
    let pdfFile: (String) throws -> URL
    let onBack: () -> Void
    @State private var shows: SharedLogbook.Shows

    init(
        car: GarageShown.Car,
        distanceSymbol: String,
        logbook: @escaping (SharedLogbook.Shows) -> SharedLogbook,
        pdfFile: @escaping (String) throws -> URL,
        onBack: @escaping () -> Void,
        startsShowing: SharedLogbook.Shows = SharedLogbook.Shows()
    ) {
        self.car = car
        self.distanceSymbol = distanceSymbol
        self.logbook = logbook
        self.pdfFile = pdfFile
        self.onBack = onBack
        _shows = State(initialValue: startsShowing)
    }

    var body: some View {
        let shared = logbook(shows)
        let today = Date()
        SharePdfScreen(
            title: ShareLogbookWords.title,
            carName: car.name,
            intro: ShareLogbookWords.line,
            showHead: ShareLogbookWords.showHead,
            seesHead: ShareLogbookWords.seesHead,
            make: shared.rows.isEmpty ? nil : { try write(shared, on: today) },
            onBack: onBack
        ) {
            SwitchRow(title: ShareLogbookWords.vin, help: ShareLogbookWords.vinHelp, on: shows.vin) { shows.vin = $0 }
            RowRule()
            SwitchRow(title: ShareLogbookWords.details, help: ShareLogbookWords.detailsHelp, on: shows.details) { shows.details = $0 }
            RowRule()
            SwitchRow(title: ShareLogbookWords.codes, help: ShareLogbookWords.codesHelp, on: shows.codes) { shows.codes = $0 }
        } page: {
            SharedPagePreview(model: ShareLogbookWords.model(car), logbook: shared, symbol: distanceSymbol, shared: today)
        }
    }

    private func write(_ shared: SharedLogbook, on day: Date) throws -> URL {
        let url = try pdfFile(ShareLogbookWords.fileName(car.name))
        try LogbookPdf(model: ShareLogbookWords.model(car), logbook: shared, symbol: distanceSymbol, shared: day).write(to: url)
        return url
    }
}
