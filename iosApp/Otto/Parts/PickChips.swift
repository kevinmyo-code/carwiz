import SwiftUI

struct PickChip: View {
    let text: String
    let on: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Chip(text: text, tone: on ? .selected : .neutral)
                .frame(minHeight: OttoSize.touch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}

struct ChipFlow: Layout {
    let spacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let lines = wrapped(width: proposal.width ?? .infinity, subviews: subviews)
        let height = lines.map(\.height).reduce(0, +)
        return CGSize(width: proposal.width ?? lines.map(\.width).max() ?? 0, height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var top = bounds.minY
        for line in wrapped(width: bounds.width, subviews: subviews) {
            var left = bounds.minX
            for index in line.members {
                let size = subviews[index].sizeThatFits(.unspecified)
                subviews[index].place(at: CGPoint(x: left, y: top), proposal: ProposedViewSize(size))
                left += size.width + spacing
            }
            top += line.height
        }
    }

    private struct Line {
        var members: [Int] = []
        var width: CGFloat = 0
        var height: CGFloat = 0
    }

    private func wrapped(width: CGFloat, subviews: Subviews) -> [Line] {
        var lines: [Line] = []
        var line = Line()
        for index in subviews.indices {
            let size = subviews[index].sizeThatFits(.unspecified)
            let widened = line.members.isEmpty ? size.width : line.width + spacing + size.width
            if widened > width, !line.members.isEmpty {
                lines.append(line)
                line = Line()
            }
            line.width = line.members.isEmpty ? size.width : line.width + spacing + size.width
            line.height = max(line.height, size.height)
            line.members.append(index)
        }
        if !line.members.isEmpty {
            lines.append(line)
        }
        return lines
    }
}
