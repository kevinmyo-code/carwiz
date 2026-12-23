import SwiftUI

struct BlocksPage<Content: View>: View {
    let title: String
    var line: String? = nil
    let onBack: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(title, line: line)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    content
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

struct WaitingBlock: View {
    let text: String

    var body: some View {
        Block {
            Muted(text: text)
                .modifier(Breathing(lowest: WaitingBlock.lowest))
        }
    }

    private static let lowest = 0.5
}
