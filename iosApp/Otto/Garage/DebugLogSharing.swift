import SwiftUI

struct DebugLogSharing: ViewModifier {
    @ObservedObject var debugLog: DebugLogModel

    func body(content: Content) -> some View {
        ZStack(alignment: .bottom) {
            content
            if let notShared = debugLog.notShared {
                Toast(text: GarageWords.debugLogNotShared, key: notShared, shownFor: GarageToasts.failureShownFor) {
                    debugLog.notSharedGone(notShared)
                }
            }
        }
        .sheet(item: $debugLog.file) { file in
            ShareSheet(file: file)
                .presentationDetents([.medium, .large])
        }
    }
}
