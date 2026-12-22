import SwiftUI

struct UndoToast: View {
    let text: String
    let action: String
    let key: Int64
    let shownFor: Double
    let onUndo: () -> Void
    let onGone: () -> Void
    @Environment(\.moves) private var moves

    var body: some View {
        HStack(spacing: 0) {
            OttoText(text, .strong, color: OttoColors.onInk)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, OttoSpace.gutter)
            TextButton(text: action, color: OttoColors.onInk, action: onUndo)
        }
        .padding(.leading, OttoSpace.block)
        .padding(.trailing, OttoSpace.near)
        .background(OttoColors.ink, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
        .padding(.horizontal, OttoSpace.edge)
        .padding(.bottom, OttoSpace.section)
        .task(id: key) {
            AccessibilityNotification.Announcement(text).post()
            try? await Task.sleep(for: .seconds(shownFor + (moves ? OttoMotion.arrive : 0)))
            if !Task.isCancelled {
                onGone()
            }
        }
        .transition(.toast(moves: moves))
    }
}
