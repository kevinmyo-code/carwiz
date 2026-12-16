import SwiftUI

struct OttoType {
    let font: String
    let size: CGFloat
    let tracking: CGFloat
    let line: CGFloat
    let caps: Bool

    static let state = OttoType(font: "BarlowCondensed-Bold", size: 44, tracking: 0.01, line: 46, caps: true)
    static let figure = OttoType(font: "BarlowCondensed-SemiBold", size: 40, tracking: 0, line: 40, caps: false)
    static let title = OttoType(font: "BarlowCondensed-Bold", size: 28, tracking: 0, line: 32, caps: false)
    static let speech = OttoType(font: "Newsreader16pt-Regular", size: 21, tracking: 0, line: 30, caps: false)
    static let code = OttoType(font: "BarlowCondensed-Bold", size: 20, tracking: 0.03, line: 24, caps: false)
    static let heading = OttoType(font: "BarlowSemiCondensed-SemiBold", size: 18, tracking: 0, line: 24, caps: false)
    static let button = OttoType(font: "BarlowSemiCondensed-SemiBold", size: 18, tracking: 0.01, line: 24, caps: false)
    static let lead = OttoType(font: "BarlowSemiCondensed-Regular", size: 18, tracking: 0, line: 26, caps: false)
    static let body = OttoType(font: "BarlowSemiCondensed-Regular", size: 16, tracking: 0, line: 24, caps: false)
    static let strong = OttoType(font: "BarlowSemiCondensed-SemiBold", size: 16, tracking: 0, line: 24, caps: false)
    static let small = OttoType(font: "BarlowSemiCondensed-Medium", size: 14, tracking: 0, line: 20, caps: false)
    static let label = OttoType(font: "BarlowCondensed-SemiBold", size: 14, tracking: 0.08, line: 16, caps: true)

    func line(_ height: CGFloat) -> OttoType {
        OttoType(font: font, size: size, tracking: tracking, line: height, caps: caps)
    }

    func sized(_ points: CGFloat, line height: CGFloat) -> OttoType {
        OttoType(font: font, size: points, tracking: tracking, line: height, caps: caps)
    }

    var face: Font {
        .custom(font, fixedSize: size)
    }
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
            .font(type.face)
            .monospacedDigit()
            .tracking(type.tracking * type.size)
            .lineSpacing(max(0, type.line - type.size * 1.2))
            .foregroundStyle(color)
    }
}
