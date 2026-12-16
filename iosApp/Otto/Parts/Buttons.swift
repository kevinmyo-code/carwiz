import SwiftUI

struct MainButton: View {
    let text: String
    var wide = true
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            OttoText(text, .button, color: OttoColors.onInk)
                .padding(.horizontal, OttoSize.buttonPadding)
                .frame(maxWidth: wide ? .infinity : nil, minHeight: OttoSize.button)
                .background(OttoColors.ink, in: RoundedRectangle(cornerRadius: OttoRadius.control))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : OttoButtonLook.offOpacity)
    }
}

struct SecondButton: View {
    let text: String
    var wide = true
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            OttoText(text, .button)
                .padding(.horizontal, OttoSize.buttonPadding)
                .frame(maxWidth: wide ? .infinity : nil, minHeight: OttoSize.button)
                .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : OttoButtonLook.offOpacity)
    }
}

struct QuietButton: View {
    let text: String
    var color: Color = OttoColors.ink
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            OttoText(text, .strong, color: color)
                .underline(color: color)
                .padding(.horizontal, OttoSpace.row)
                .frame(minHeight: OttoSize.touch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

struct CallButton: View {
    let text: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            OttoText(text, .button, color: OttoColors.onCall)
                .lineLimit(1)
                .padding(.horizontal, OttoSize.buttonPadding)
                .frame(maxWidth: .infinity, minHeight: OttoSize.wideCall)
                .background(OttoColors.call, in: RoundedRectangle(cornerRadius: OttoRadius.control))
        }
        .buttonStyle(.plain)
    }
}

private enum OttoButtonLook {
    static let offOpacity = 0.38
}
