import SwiftUI
import UIKit

enum OttoColors {
    static let page = tone(dark: 0x0E1012, light: 0xF1F2F2)
    static let card = tone(dark: 0x16191C, light: 0xFFFFFF)
    static let callPage = tone(dark: 0x000000, light: 0xFFFFFF)
    static let ink = tone(dark: 0xF1F3F4, light: 0x101214)
    static let onInk = tone(dark: 0x0E1012, light: 0xFFFFFF)
    static let muted = tone(dark: 0xA7AFB7, light: 0x444B52)
    static let line = tone(dark: 0x737C85, light: 0x6A7178)
    static let bezel = tone(dark: 0x737C85, light: 0x101214)
    static let ruleStrong = tone(dark: 0x3D454D, light: 0x101214)
    static let quiet = tone(dark: 0x2A3036, light: 0xD0D4D7)
    static let key = tone(dark: 0x1B1F23, light: 0xFFFFFF)
    static let call = tone(dark: 0x1E8469, light: 0x1E8469)
    static let onCall = tone(dark: 0xFFFFFF, light: 0xFFFFFF)
    static let hangUp = tone(dark: 0xC92A2A, light: 0xC92A2A)
    static let onHangUp = tone(dark: 0xFFFFFF, light: 0xFFFFFF)
    static let fault = tone(dark: 0xF5A524, light: 0x8A4B00)
    static let scrim = Color(UIColor { traits in traits.userInterfaceStyle == .dark ? rgb(0x000000, alpha: 0.64) : rgb(0x101214, alpha: 0.48) })
    static let tickOff = Color(UIColor { traits in traits.userInterfaceStyle == .dark ? rgb(0x2A3036) : .clear })
    static let tickOffEdge = tone(dark: 0x2A3036, light: 0x7A8188)

    private static func tone(dark: UInt32, light: UInt32) -> Color {
        Color(UIColor { traits in traits.userInterfaceStyle == .dark ? rgb(dark) : rgb(light) })
    }

    private static func rgb(_ hex: UInt32, alpha: CGFloat = 1) -> UIColor {
        UIColor(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: alpha
        )
    }
}
