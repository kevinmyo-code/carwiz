import SwiftUI

enum OttoSurface {
    case page
    case card

    var control: Color {
        switch self {
        case .page: OttoColors.card
        case .card: OttoColors.sunk
        }
    }
}

private struct OttoSurfaceKey: EnvironmentKey {
    static let defaultValue = OttoSurface.page
}

private struct FootButtonsKey: EnvironmentKey {
    static let defaultValue = false
}

extension EnvironmentValues {
    var ottoSurface: OttoSurface {
        get { self[OttoSurfaceKey.self] }
        set { self[OttoSurfaceKey.self] = newValue }
    }

    var footButtons: Bool {
        get { self[FootButtonsKey.self] }
        set { self[FootButtonsKey.self] = newValue }
    }
}
