import SwiftUI

struct Chip: View {
    enum Tone {
        case alert
        case onAlert
        case overdue
        case neutral
        case selected
    }

    let text: String
    let tone: Tone

    var body: some View {
        OttoText(text, .label, color: ink)
            .lineLimit(1)
            .padding(.horizontal, OttoSize.chipPadding)
            .frame(minHeight: OttoSize.chip)
            .background(fill, in: Capsule())
    }

    private var fill: Color {
        switch tone {
        case .alert: OttoColors.alert
        case .onAlert: OttoColors.onAlert
        case .overdue: OttoColors.warning
        case .neutral: OttoColors.sunk
        case .selected: OttoColors.ink
        }
    }

    private var ink: Color {
        switch tone {
        case .alert: OttoColors.onAlert
        case .onAlert: OttoColors.alert
        case .overdue: OttoColors.onWarning
        case .neutral: OttoColors.ink
        case .selected: OttoColors.onInk
        }
    }
}
