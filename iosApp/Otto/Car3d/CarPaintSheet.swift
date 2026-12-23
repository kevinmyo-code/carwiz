import SwiftUI

struct CarPaintSheet: View {
    let picked: CarPaint?
    let onPick: (CarPaint) -> Void
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: Words.car3dPaint, onDismiss: onDismiss) {
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: OttoSize.touch), spacing: OttoSpace.near)], alignment: .leading, spacing: OttoSpace.near) {
                    ForEach(CarPaint.all) { paint in
                        swatch(paint)
                    }
                }
                if let picked {
                    Muted(text: Car3dWords.paint(picked))
                }
            }
        } buttons: {
            TonalButton(text: Words.done, action: onDismiss)
        }
    }

    private func swatch(_ paint: CarPaint) -> some View {
        let selected = paint == picked
        return Button {
            onPick(paint)
        } label: {
            PaintDot(paint: paint)
                .overlay(Circle().strokeBorder(selected ? OttoColors.ink : .clear, lineWidth: OttoStroke.trace))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Car3dWords.paint(paint))
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

struct PaintKey: View {
    let paint: CarPaint
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            PaintDot(paint: paint)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Words.car3dPaint)
    }
}

private struct PaintDot: View {
    let paint: CarPaint

    var body: some View {
        Circle()
            .fill(color)
            .overlay(Circle().strokeBorder(OttoColors.muted, lineWidth: OttoStroke.rule))
            .padding(OttoSpace.tight + OttoStroke.trace)
            .frame(width: OttoSize.touch, height: OttoSize.touch)
            .contentShape(Circle())
    }

    private var color: Color {
        guard let hex = UInt32(paint.hex.dropFirst(), radix: 16) else {
            preconditionFailure("\(paint.hex) is not a color")
        }
        let part = { (shift: UInt32) in Double((hex >> shift) & 0xFF) / 255 }
        return Color(red: part(16), green: part(8), blue: part(0))
    }
}
