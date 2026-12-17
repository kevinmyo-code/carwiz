import SwiftUI

enum Appearance: String, CaseIterable, Identifiable {
    case followSystem = "system"
    case dark
    case light

    static let storageKey = "appearance"

    var id: String { rawValue }

    var scheme: ColorScheme? {
        switch self {
        case .followSystem:
            return nil
        case .dark:
            return .dark
        case .light:
            return .light
        }
    }

    var name: String {
        switch self {
        case .followSystem:
            return "Follow system"
        case .dark:
            return "Dark"
        case .light:
            return "Light"
        }
    }

    var about: String {
        switch self {
        case .followSystem:
            return "Uses the dark or light setting of your phone"
        case .dark:
            return "A backlit cluster, for night and the garage"
        case .light:
            return "A printed gauge face, for daylight"
        }
    }
}
