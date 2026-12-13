import SwiftUI

struct OttoType {
    let font: String
    let size: CGFloat
    let tracking: CGFloat
    let line: CGFloat
    let caps: Bool

    static let display = OttoType(font: "BarlowCondensed-Bold", size: 48, tracking: 0.04, line: 48, caps: true)
    static let state = OttoType(font: "BarlowCondensed-Bold", size: 44, tracking: 0.01, line: 46, caps: true)
    static let title = OttoType(font: "BarlowCondensed-Bold", size: 28, tracking: 0, line: 32, caps: false)
    static let speech = OttoType(font: "BarlowCondensed-Medium", size: 22, tracking: 0, line: 30, caps: false)
    static let heading = OttoType(font: "BarlowSemiCondensed-SemiBold", size: 18, tracking: 0, line: 24, caps: false)
    static let lead = OttoType(font: "BarlowSemiCondensed-Regular", size: 18, tracking: 0, line: 26, caps: false)
    static let strong = OttoType(font: "BarlowSemiCondensed-SemiBold", size: 16, tracking: 0, line: 24, caps: false)
    static let small = OttoType(font: "BarlowSemiCondensed-Medium", size: 14, tracking: 0, line: 18, caps: false)
    static let label = OttoType(font: "BarlowCondensed-SemiBold", size: 14, tracking: 0.08, line: 16, caps: true)
}

struct OttoText: View {
    let words: String
    let type: OttoType
    var color: Color = OttoColors.ink

    init(_ words: String, _ type: OttoType, color: Color = OttoColors.ink) {
        self.words = words
        self.type = type
        self.color = color
    }

    var body: some View {
        Text(type.caps ? words.uppercased() : words)
            .font(.custom(type.font, fixedSize: type.size))
            .monospacedDigit()
            .tracking(type.tracking * type.size)
            .lineSpacing(max(0, type.line - type.size * 1.2))
            .foregroundStyle(color)
    }
}
