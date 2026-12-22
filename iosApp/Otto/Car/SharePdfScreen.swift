import SwiftUI

struct MadeFile {
    let url: URL
    let unsealed: Bool
}

struct SharePdfScreen<Switches: View, Page: View>: View {
    let title: String
    let carName: String
    let intro: String
    let showHead: String
    let seesHead: String
    let make: (() async throws -> MadeFile)?
    var makeSpreadsheet: (() throws -> URL)? = nil
    var foot: String? = nil
    var after: OpenPageRow? = nil
    let onBack: () -> Void
    @ViewBuilder let switches: Switches
    @ViewBuilder let page: Page
    @State private var made: SharedFile?
    @State private var making = false
    @State private var unsealed = false
    @State private var failure: Failure?
    @State private var failures: Int64 = 0

    private struct Failure {
        let key: Int64
        let words: String
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(title, line: carName)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        OttoText(intro, .body, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.horizontal, OttoSpace.row)
                        Block(head: showHead, spacing: 0) {
                            switches
                        }
                        Block(head: seesHead) {
                            page
                        }
                        if let foot {
                            OttoText(foot, .body, color: OttoColors.muted)
                                .fixedSize(horizontal: false, vertical: true)
                                .padding(.horizontal, OttoSpace.row)
                        }
                        if let after {
                            Block(spacing: 0) {
                                after
                            }
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
                buttons
                    .environment(\.footButtons, true)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSize.callPillFoot)
            }
            if let failure {
                Toast(text: failure.words, key: failure.key, shownFor: GarageOverlays.failureShownFor) {
                    if self.failure?.key == failure.key {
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

    private var buttons: some View {
        VStack(spacing: OttoSpace.near) {
            if unsealed {
                OttoText(Words.shareUnsealedNotice, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            SolidButton(text: making ? Words.shareMaking : Words.shareMakePdf, enabled: make != nil && !making, action: sharePdf)
            if let makeSpreadsheet {
                TonalButton(text: Words.shareMakeSpreadsheet, enabled: !making) { shareSpreadsheet(makeSpreadsheet) }
            }
        }
    }

    private func sharePdf() {
        guard let make else { return }
        making = true
        unsealed = false
        Task { @MainActor in
            defer { making = false }
            do {
                let file = try await make()
                unsealed = file.unsealed
                made = SharedFile(url: file.url)
            } catch {
                fail(Words.sharePdfFailed)
            }
        }
    }

    private func shareSpreadsheet(_ make: () throws -> URL) {
        do {
            made = SharedFile(url: try make())
        } catch {
            fail(Words.shareSpreadsheetFailed)
        }
    }

    private func fail(_ words: String) {
        failures += 1
        failure = Failure(key: failures, words: words)
    }
}
