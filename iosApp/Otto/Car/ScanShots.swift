import PDFKit
import SwiftUI

enum ScanShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "share-scan": AnyView(screen(SharedScan.Shows()))
        case "share-scan-all": AnyView(screen(everything))
        case "share-scan-pdf": AnyView(FirstPdfPage(printed: PrintedScan(car: car, scan: scan(everything), symbol: "mi")))
        default: nil
        }
    }

    private static func screen(_ shows: SharedScan.Shows) -> ShareScanScreen {
        ShareScanScreen(car: car, distanceSymbol: "mi", hasGuess: true, scan: scan, pdfFile: { FileManager.default.temporaryDirectory.appendingPathComponent($0) }, onBack: {}, startsShowing: shows)
    }

    private static let everything = SharedScan.Shows(vin: true, guess: true)

    private static let car = GarageShot.cars[0]

    private static func scan(_ shows: SharedScan.Shows) -> SharedScan {
        SharedScan(
            scanned: GarageShot.scanned,
            vin: shows.vin ? car.vin : nil,
            odometer: SharedScan.Odometer(distance: 148_210, source: .car, read: GarageShot.scanned),
            codes: [
                SharedScan.Code(code: "P0301", kinds: [.stored, .permanent], meaning: "Cylinder 1 Misfire Detected"),
                SharedScan.Code(code: "P0171", kinds: [.pending], meaning: "System Too Lean (Bank 1)"),
            ],
            noCodes: false,
            codesNotRead: [],
            bmw: nil,
            frame: .stored(code: "P0301", CodeFrame.Sheet(read: GarageShot.scanned, condition: .idle, rows: frameRows)),
            readiness: SharedScan.Readiness(lightOn: true, monitors: monitors),
            lastClear: GarageShot.scanned.addingTimeInterval(-40 * 86_400),
            guesses: shows.guess ? [SharedScan.Guess(codes: ["P0301"], repairs: ["ignition coil", "spark plugs"], call: GarageShot.scanned.addingTimeInterval(3_600))] : []
        )
    }

    private static let frameRows = [
        CodeFrame.Row(name: "Engine load", figure: "31", unit: "%", bar: nil),
        CodeFrame.Row(name: "Coolant temperature", figure: "190", unit: "°F", bar: nil),
        CodeFrame.Row(name: "Short term fuel trim bank 1", figure: "+6.3", unit: "%", bar: nil),
        CodeFrame.Row(name: "Long term fuel trim bank 1", figure: "+14.1", unit: "%", bar: nil),
        CodeFrame.Row(name: "Short term fuel trim bank 2", figure: "+0.8", unit: "%", bar: nil),
        CodeFrame.Row(name: "Long term fuel trim bank 2", figure: "+2.3", unit: "%", bar: nil),
        CodeFrame.Row(name: "Engine speed", figure: "780", unit: "rpm", bar: nil),
        CodeFrame.Row(name: "Vehicle speed", figure: "0", unit: "mph", bar: nil),
        CodeFrame.Row(name: "Mass air flow", figure: "4.6", unit: "g/s", bar: nil),
        CodeFrame.Row(name: "Throttle position", figure: nil, unit: "%", bar: nil),
    ]

    private static let monitors = [
        LastScan.MonitorRow(monitor: "Misfire", ready: true),
        LastScan.MonitorRow(monitor: "FuelSystem", ready: true),
        LastScan.MonitorRow(monitor: "Components", ready: true),
        LastScan.MonitorRow(monitor: "Catalyst", ready: false),
        LastScan.MonitorRow(monitor: "EvaporativeSystem", ready: false),
        LastScan.MonitorRow(monitor: "OxygenSensor", ready: true),
        LastScan.MonitorRow(monitor: "OxygenSensorHeater", ready: true),
        LastScan.MonitorRow(monitor: "EgrSystem", ready: true),
    ]
}

private struct FirstPdfPage: View {
    let printed: PrintedScan

    var body: some View {
        Image(uiImage: picture)
            .resizable()
            .scaledToFit()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(OttoColors.sunk.ignoresSafeArea())
    }

    private var picture: UIImage {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("share-scan-shot.pdf")
        do {
            try ScanPdf(printed: printed).write(to: url)
        } catch {
            preconditionFailure("the scan PDF was not written: \(error)")
        }
        guard let page = PDFDocument(url: url)?.page(at: 0) else {
            preconditionFailure("the scan PDF has no first page")
        }
        return page.thumbnail(of: CGSize(width: PdfPage.paper.width * 2, height: PdfPage.paper.height * 2), for: .mediaBox)
    }
}
