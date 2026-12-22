import SwiftUI

struct LoadedList<Content: View>: View {
    let loading: Bool
    @ViewBuilder let content: Content
    @Environment(\.moves) private var moves
    @State private var waited = false

    var body: some View {
        ZStack(alignment: .topLeading) {
            if !loading {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    content
                }
                .transition(arrives)
            } else if waited {
                RowsPlaceholder()
                    .transition(placeholderChange)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .task(id: loading) {
            waited = false
            guard loading else { return }
            try? await Task.sleep(for: .seconds(OttoMotion.placeholderAfter))
            if !Task.isCancelled {
                waited = true
            }
        }
    }

    private var arrives: AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(insertion: .opacity.animation(OttoMotion.out(OttoMotion.arrive)), removal: .identity)
    }

    private var placeholderChange: AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .opacity.animation(OttoMotion.out(OttoMotion.arrive)),
            removal: .leaving(freesItsSpace: true).animation(OttoMotion.out(OttoMotion.leave))
        )
    }
}

private struct RowsPlaceholder: View {
    var body: some View {
        Block(spacing: 0) {
            ForEach(Array(RowsPlaceholder.titles.enumerated()), id: \.offset) { index, title in
                if index > 0 {
                    RowRule()
                }
                VStack(alignment: .leading, spacing: OttoSpace.near) {
                    line(title)
                    line(RowsPlaceholder.detail)
                }
                .modifier(Breathing(lowest: RowsPlaceholder.lowest))
                .frame(minHeight: OttoSize.listRow)
                .padding(.vertical, OttoSpace.tight)
            }
        }
        .accessibilityHidden(true)
    }

    private func line(_ share: CGFloat) -> some View {
        GeometryReader { row in
            Capsule()
                .fill(OttoColors.segmentOff)
                .frame(width: row.size.width * share)
        }
        .frame(height: RowsPlaceholder.thick)
    }

    private static let titles: [CGFloat] = [0.52, 0.64, 0.4]
    private static let detail: CGFloat = 0.88
    private static let thick: CGFloat = 14
    private static let lowest = 0.45
}
