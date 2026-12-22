import SwiftUI

struct HistorySharing {
    let pdf: (PrintedHistory, String) async throws -> MadeFile
    let spreadsheet: ([[String]], String) throws -> URL
}

struct ShareHistoryScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let history: (SharedHistory.Shows) -> SharedHistory
    let sharing: HistorySharing
    let onGive: () -> Void
    let onBack: () -> Void
    @State private var shows: SharedHistory.Shows

    init(
        car: GarageShown.Car,
        distanceSymbol: String,
        history: @escaping (SharedHistory.Shows) -> SharedHistory,
        sharing: HistorySharing,
        onGive: @escaping () -> Void,
        onBack: @escaping () -> Void,
        startsShowing: SharedHistory.Shows = SharedHistory.Shows()
    ) {
        self.car = car
        self.distanceSymbol = distanceSymbol
        self.history = history
        self.sharing = sharing
        self.onGive = onGive
        self.onBack = onBack
        _shows = State(initialValue: startsShowing)
    }

    var body: some View {
        let shared = history(shows)
        let printed = PrintedHistory(car: car, history: shared, symbol: distanceSymbol, shared: Date())
        SharePdfScreen(
            title: Words.shareHistory,
            carName: car.name,
            intro: Words.shareIntro,
            showHead: Words.shareShow,
            seesHead: Words.shareBuyerSees,
            make: shared.isEmpty ? nil : { try await sharing.pdf(printed, ShareHistoryWords.pdfName(car.name)) },
            makeSpreadsheet: shared.rows.isEmpty ? nil : { try sharing.spreadsheet(HistorySpreadsheet.rows(shared), ShareHistoryWords.spreadsheetName(car.name)) },
            foot: Words.shareOnlyPdfSealed,
            after: OpenPageRow(name: Words.giveCar, line: Words.giveCarLine, action: onGive),
            onBack: onBack
        ) {
            SwitchRow(title: Words.shareVinSwitch, help: Words.shareVinHelp, on: shows.vin) { shows.vin = $0 }
            RowRule()
            SwitchRow(title: Words.shareHealthSwitch, help: Words.shareHealthHelp, on: shows.health) { shows.health = $0 }
            RowRule()
            SwitchRow(title: Words.shareDetailsSwitch, help: Words.shareDetailsHelp, on: shows.details) { shows.details = $0 }
        } page: {
            SharedPagePreview(printed: printed, symbol: distanceSymbol)
        }
    }
}
