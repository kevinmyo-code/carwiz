import SwiftUI

struct SegmentedChoice<Part: Hashable>: View {
    let parts: [Part]
    let picked: Part?
    let word: (Part) -> String
    let onPick: (Part?) -> Void

    var body: some View {
        HStack(spacing: OttoSize.segmentedInset) {
            ForEach(parts, id: \.self) { part in
                SegmentPart(text: word(part), on: part == picked) {
                    onPick(part == picked ? nil : part)
                }
            }
        }
        .padding(OttoSize.segmentedInset)
        .frame(height: OttoSize.segmented)
        .background(OttoColors.sunk, in: Capsule())
    }
}

private struct SegmentPart: View {
    let text: String
    let on: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            OttoText(text, .button, color: on ? OttoColors.onInk : OttoColors.ink)
                .lineLimit(1)
                .minimumScaleFactor(OttoType.small.size / OttoType.button.size)
                .padding(.horizontal, OttoSize.segmentedInset)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(on ? OttoColors.ink : Color.clear, in: Capsule())
                .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}
