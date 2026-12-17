import SwiftUI

struct TickBar: View {
    let count: Int
    let lit: Int
    var start: CGFloat = TickBar.side
    var end: CGFloat = TickBar.side

    var body: some View {
        HStack(spacing: TickBar.gap) {
            ForEach(0..<count, id: \.self) { tick in
                if tick < lit {
                    Tick().fill(OttoColors.ink)
                } else {
                    Tick().fill(OttoColors.tickOff)
                        .overlay(Tick().stroke(OttoColors.tickOffEdge, lineWidth: OttoStroke.rule * 2).clipShape(Tick()))
                }
            }
        }
        .padding(.leading, start)
        .padding(.trailing, end)
        .frame(height: TickBar.height)
        .accessibilityHidden(true)
    }

    private static let height: CGFloat = 8
    private static let gap: CGFloat = 3
    static let side: CGFloat = 2
}
