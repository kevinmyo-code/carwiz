import SwiftUI

struct NormalBar: View {
    let bar: CodeFrame.Bar

    var body: some View {
        GeometryReader { space in
            let radius = NormalBar.dot / 2
            let x = { (fraction: Double) in radius + CGFloat(fraction) * (space.size.width - NormalBar.dot) }
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(OttoColors.segmentOff)
                    .frame(height: OttoSize.segment)
                if let normal = bar.normal {
                    Capsule()
                        .fill(OttoColors.muted.opacity(NormalBar.shade))
                        .frame(width: x(normal.to) - x(normal.from), height: OttoSize.segment)
                        .offset(x: x(normal.from))
                }
                Circle()
                    .fill(bar.outside ? OttoColors.fault : OttoColors.ink)
                    .padding(NormalBar.ring)
                    .background(OttoColors.card, in: Circle())
                    .frame(width: NormalBar.dot, height: NormalBar.dot)
                    .offset(x: x(bar.dot) - radius)
            }
            .frame(maxHeight: .infinity)
        }
        .frame(height: NormalBar.dot)
        .accessibilityHidden(true)
    }

    private static let dot: CGFloat = 16
    private static let ring: CGFloat = 3
    private static let shade = 0.45
}
