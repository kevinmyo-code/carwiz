import SwiftUI

struct TroubleCodeScreen: View {
    let code: CarCodes.Row
    let facts: CodeFacts
    let trend: CodeFrame.Trend?
    let onDeeperLook: (() -> Void)?
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            BlocksPage(title: Words.cardCodeLabel, onBack: onBack) {
                CodeHero(code: code)
                CodeFactsBlocks(facts: facts)
                FreezeFrameBlock(frame: code.frame)
                if let trend {
                    FrameTrendBlock(trend: trend)
                }
            }
            if let onDeeperLook {
                CallPill(title: Words.codeDeeperLook, line: Words.codeDeeperLookAbout, action: onDeeperLook)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}
