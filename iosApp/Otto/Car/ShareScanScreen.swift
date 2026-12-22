import SwiftUI

struct ShareScanScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let hasGuess: Bool
    let scan: (SharedScan.Shows) -> SharedScan?
    let pdfFile: (String) throws -> URL
    let onBack: () -> Void
    @State private var shows: SharedScan.Shows

    init(
        car: GarageShown.Car,
        distanceSymbol: String,
        hasGuess: Bool,
        scan: @escaping (SharedScan.Shows) -> SharedScan?,
        pdfFile: @escaping (String) throws -> URL,
        onBack: @escaping () -> Void,
        startsShowing: SharedScan.Shows = SharedScan.Shows()
    ) {
        self.car = car
        self.distanceSymbol = distanceSymbol
        self.hasGuess = hasGuess
        self.scan = scan
        self.pdfFile = pdfFile
        self.onBack = onBack
        _shows = State(initialValue: startsShowing)
    }

    var body: some View {
        let printed = scan(shows).map { PrintedScan(car: car, scan: $0, symbol: distanceSymbol) }
        SharePdfScreen(
            title: Words.shareScan,
            carName: car.name,
            intro: Words.shareScanIntro,
            showHead: Words.shareScanShow,
            seesHead: Words.shareScanMechanicSees,
            make: printed.map { printed in return { try write(printed) } },
            onBack: onBack
        ) {
            SwitchRow(title: Words.shareVinSwitch, help: Words.shareScanVinHelp, on: shows.vin) { shows.vin = $0 }
            if hasGuess {
                RowRule()
                SwitchRow(title: Words.shareScanGuessSwitch, help: Words.shareScanGuessHelp, on: shows.guess) { shows.guess = $0 }
            }
        } page: {
            if let printed {
                PrintedScanPreview(printed: printed)
            }
        }
    }

    private func write(_ printed: PrintedScan) throws -> MadeFile {
        let url = try pdfFile(ShareScanWords.fileName(car.name))
        try ScanPdf(printed: printed).write(to: url)
        return MadeFile(url: url, unsealed: false)
    }
}
