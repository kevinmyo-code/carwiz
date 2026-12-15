import SwiftUI

struct UndoToast: View {
    let text: String
    let action: String
    let key: Int64
    let shownFor: Double
    let onUndo: () -> Void
    let onGone: () -> Void

    var body: some View {
        HStack(spacing: 0) {
            OttoText(text, .strong, color: OttoColors.onInk)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, OttoSpace.gutter)
            QuietButton(text: action, color: OttoColors.onInk, action: onUndo)
        }
        .padding(.leading, OttoSpace.gutter)
        .padding(.trailing, OttoSpace.near)
        .background(OttoColors.ink, in: RoundedRectangle(cornerRadius: OttoRadius.control))
        .padding(.horizontal, OttoSpace.gutter)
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
