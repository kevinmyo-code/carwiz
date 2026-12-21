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
            return Words.appearanceFollowSystem
        case .dark:
            return Words.appearanceDark
        case .light:
            return Words.appearanceLight
        }
    }

    var about: String {
        switch self {
        case .followSystem:
            return Words.appearanceFollowSystemAbout
        case .dark:
            return Words.appearanceDarkAbout
        case .light:
            return Words.appearanceLightAbout
        }
    }
}
