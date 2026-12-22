import SwiftUI

struct SharePdfScreen<Switches: View, Page: View>: View {
    let title: String
    let carName: String
    let intro: String
    let showHead: String
    let seesHead: String
    let make: (() throws -> URL)?
    let onBack: () -> Void
    @ViewBuilder let switches: Switches
    @ViewBuilder let page: Page
    @State private var made: SharedFile?
    @State private var failure: Int64?
    @State private var failures: Int64 = 0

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
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
                SolidButton(text: Words.shareMakePdf, enabled: make != nil, action: share)
                    .environment(\.footButtons, true)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSize.callPillFoot)
            }
            if let failure {
                Toast(text: Words.sharePdfFailed, key: failure, shownFor: GarageOverlays.failureShownFor) {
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

    private func share() {
        guard let make else { return }
        do {
            made = SharedFile(url: try make())
        } catch {
            failures += 1
            failure = failures
        }
    }
}
