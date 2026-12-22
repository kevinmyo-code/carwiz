import SwiftUI
import UIKit

enum OttoColors {
    static let page = tone(dark: 0x0B100F, light: 0xEAEFEC)
    static let card = tone(dark: 0x161D1B, light: 0xFFFFFF)
    static let sunk = tone(dark: 0x222B28, light: 0xE4EAE7)
    static let ink = tone(dark: 0xEFF4F2, light: 0x0F1513)
    static let onInk = tone(dark: 0x0B100F, light: 0xFFFFFF)
    static let muted = tone(dark: 0xA2AEAA, light: 0x4A5552)
    static let line = tone(dark: 0x7B8783, light: 0x66716D)
    static let quiet = tone(dark: 0x252E2B, light: 0xE1E7E4)
    static let segmentOff = tone(dark: 0x2B3532, light: 0xD5DDD9)
    static let sketchEdge = tone(dark: 0x515A57, light: 0xB3B8B6)
    static let alert = tone(dark: 0x3A2A08, light: 0xFCE2A9)
    static let onAlert = tone(dark: 0xFFDD9C, light: 0x2E1E00)
    static let fault = tone(dark: 0xF5B546, light: 0x8A4B00)
    static let warning = tone(dark: 0xF5A524, light: 0xF5A524)
    static let onWarning = tone(dark: 0x14110A, light: 0x14110A)
    static let call = tone(dark: 0x1E8469, light: 0x1E8469)
    static let onCall = tone(dark: 0xFFFFFF, light: 0xFFFFFF)
    static let callPage = tone(dark: 0x1E8469, light: 0x1E8469)
    static let callKey = tone(dark: 0x17705A, light: 0x17705A)
    static let hangUp = tone(dark: 0xC92A2A, light: 0xC92A2A)
    static let scan = tone(dark: 0x8AB8FF, light: 0x1D5FC4)
    static let onScan = tone(dark: 0x0B100F, light: 0xFFFFFF)
    static let paper = tone(dark: 0xFFFFFF, light: 0xFFFFFF)
    static let onPaper = tone(dark: 0x101214, light: 0x101214)
    static let paperMuted = tone(dark: 0x444B52, light: 0x444B52)
    static let paperRule = tone(dark: 0xD0D4D7, light: 0xD0D4D7)
    static let scrim = Color(UIColor { traits in traits.userInterfaceStyle == .dark ? rgb(0x000000, alpha: 0.64) : rgb(0x0F1513, alpha: 0.48) })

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
