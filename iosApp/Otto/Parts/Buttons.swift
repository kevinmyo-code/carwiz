import SwiftUI

struct SolidButton: View {
    let text: String
    var wide = true
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            PillLabel(text: text, wide: wide, ink: enabled ? OttoColors.onInk : OttoColors.line, fill: enabled ? OttoColors.ink : OttoColors.sunk)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct ScanButton: View {
    let text: String
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            PillLabel(text: text, wide: true, ink: enabled ? OttoColors.onScan : OttoColors.line, fill: enabled ? OttoColors.scan : OttoColors.sunk)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct TonalButton: View {
    let text: String
    var wide = true
    var enabled = true
    var mark: Image?
    let action: () -> Void
    @Environment(\.ottoSurface) private var surface

    var body: some View {
        Button(action: action) {
            PillLabel(text: text, wide: wide, ink: enabled ? OttoColors.ink : OttoColors.line, fill: enabled ? surface.control : OttoColors.sunk, mark: mark)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct TonalLabel: View {
    let text: String
    @Environment(\.ottoSurface) private var surface

    var body: some View {
        PillLabel(text: text, wide: true, ink: OttoColors.ink, fill: surface.control)
    }
}

struct SolidLabel: View {
    let text: String

    var body: some View {
        PillLabel(text: text, wide: false, ink: OttoColors.onInk, fill: OttoColors.ink)
    }
}

struct TextButton: View {
    let text: String
    var color: Color = OttoColors.ink
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            OttoText(text, .button, color: color)
                .underline(color: color)
                .padding(.horizontal, OttoSpace.row)
                .frame(minHeight: OttoSize.touch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct PillLabel: View {
    let text: String
    let wide: Bool
    let ink: Color
    let fill: Color
    var mark: Image?
    @Environment(\.footButtons) private var foot

    var body: some View {
        HStack(spacing: OttoSpace.apart) {
            if let mark {
                mark
                    .resizable()
                    .frame(width: OttoSize.buttonMark, height: OttoSize.buttonMark)
                    .accessibilityHidden(true)
            }
            OttoText(text, .button, color: ink)
                .oneLine()
        }
        .padding(.horizontal, OttoSize.buttonPadding)
        .frame(maxWidth: wide ? .infinity : nil, minHeight: foot ? OttoSize.footButton : OttoSize.button)
        .background(fill, in: Capsule())
        .contentShape(Capsule())
    }
}
