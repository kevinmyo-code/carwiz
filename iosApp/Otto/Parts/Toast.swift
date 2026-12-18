import SwiftUI

struct Toast: View {
    let text: String
    let key: Int64
    let shownFor: Double
    let onGone: () -> Void

    var body: some View {
        OttoText(text, .strong, color: OttoColors.onInk)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
            .padding(.vertical, OttoSpace.gutter)
            .padding(.horizontal, OttoSpace.block)
            .background(OttoColors.ink, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
            .padding(.horizontal, OttoSpace.edge)
            .padding(.bottom, OttoSpace.section)
            .task(id: key) {
                AccessibilityNotification.Announcement(text).post()
                try? await Task.sleep(for: .seconds(shownFor))
                if !Task.isCancelled {
                    onGone()
                }
            }
    }
}
