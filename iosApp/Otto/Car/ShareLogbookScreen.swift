import SwiftUI

struct ShareLogbookScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let logbook: (SharedLogbook.Shows) -> SharedLogbook
    let pdfFile: (String) throws -> URL
    let onBack: () -> Void
    @State private var shows: SharedLogbook.Shows
    @State private var made: SharedFile?
    @State private var failure: Int64?
    @State private var failures: Int64 = 0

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
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(ShareLogbookWords.title, line: car.name)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        OttoText(ShareLogbookWords.line, .body, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.horizontal, OttoSpace.row)
                        switches
                        Block(head: ShareLogbookWords.seesHead) {
                            SharedPagePreview(model: ShareLogbookWords.model(car), logbook: shared, symbol: distanceSymbol, shared: today)
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
                SolidButton(text: ShareLogbookWords.makePdf, enabled: !shared.rows.isEmpty) { make(shared, on: today) }
                    .environment(\.footButtons, true)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSize.callPillFoot)
            }
            if let failure {
                Toast(text: ShareLogbookWords.pdfFailed, key: failure, shownFor: GarageOverlays.failureShownFor) {
                    if self.failure == failure {
                        self.failure = nil
                    }
                }
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .sheet(item: $made) { file in
            ShareSheet(file: file)
                .presentationDetents([.medium, .large])
        }
    }

    private var switches: some View {
        Block(head: ShareLogbookWords.showHead, spacing: 0) {
            SwitchRow(title: ShareLogbookWords.vin, help: ShareLogbookWords.vinHelp, on: shows.vin) { shows.vin = $0 }
            RowRule()
            SwitchRow(title: ShareLogbookWords.details, help: ShareLogbookWords.detailsHelp, on: shows.details) { shows.details = $0 }
            RowRule()
            SwitchRow(title: ShareLogbookWords.codes, help: ShareLogbookWords.codesHelp, on: shows.codes) { shows.codes = $0 }
        }
    }

    private func make(_ shared: SharedLogbook, on day: Date) {
        do {
            let url = try pdfFile(ShareLogbookWords.fileName(car.name))
            try LogbookPdf(model: ShareLogbookWords.model(car), logbook: shared, symbol: distanceSymbol, shared: day).write(to: url)
            made = SharedFile(url: url)
        } catch {
            failures += 1
            failure = failures
        }
    }
}
