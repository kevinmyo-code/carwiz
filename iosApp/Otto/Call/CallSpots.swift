import SwiftUI

enum CallSpot {
    case pill
    case pillDial
    case bar

    var dial: CallSpot? {
        switch self {
        case .pill: .pillDial
        case .bar, .pillDial: nil
        }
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
