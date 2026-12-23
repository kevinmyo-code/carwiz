import SwiftUI

enum CallSpot {
    case block
    case blockDial
    case pill
    case pillDial
    case bar

    var dial: CallSpot? {
        switch self {
        case .block: .blockDial
        case .pill: .pillDial
        case .bar, .blockDial, .pillDial: nil
        }
    }

    func corner(of bounds: CGRect) -> CGFloat {
        self == .block ? OttoRadius.block : bounds.height / 2
    }
}

struct CallSpots: PreferenceKey {
    static let defaultValue: [CallSpot: Anchor<CGRect>] = [:]

    static func reduce(value: inout [CallSpot: Anchor<CGRect>], nextValue: () -> [CallSpot: Anchor<CGRect>]) {
        value.merge(nextValue()) { _, latest in latest }
    }
}

extension View {
    func callSpot(_ spot: CallSpot) -> some View {
        transformAnchorPreference(key: CallSpots.self, value: .bounds) { spots, bounds in
            spots[spot] = bounds
        }
    }
}
