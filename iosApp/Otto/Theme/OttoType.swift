import SwiftUI

struct OttoType {
    let font: String
    let size: CGFloat
    let tracking: CGFloat
    let line: CGFloat

    static let hero = OttoType(font: "RedHatDisplay-Black", size: 48, tracking: -0.03, line: 50)
    static let figure = OttoType(font: "RedHatDisplay-Black", size: 40, tracking: -0.02, line: 42)
    static let state = OttoType(font: "RedHatDisplay-Black", size: 34, tracking: -0.02, line: 38)
    static let title = OttoType(font: "RedHatDisplay-ExtraBold", size: 30, tracking: -0.02, line: 34)
    static let subtitle = OttoType(font: "RedHatDisplay-ExtraBold", size: 22, tracking: -0.01, line: 28)
    static let heading = OttoType(font: "RedHatDisplay-Bold", size: 17, tracking: 0, line: 23)
    static let button = OttoType(font: "RedHatDisplay-Bold", size: 16, tracking: 0, line: 22)
    static let label = OttoType(font: "RedHatDisplay-Bold", size: 14, tracking: 0, line: 20)
    static let code = OttoType(font: "RedHatMono-Bold", size: 19, tracking: 0, line: 24)
    static let speech = OttoType(font: "RedHatText-Medium", size: 16, tracking: 0, line: 23)
    static let lead = OttoType(font: "RedHatText-Regular", size: 16, tracking: 0, line: 23)
    static let body = OttoType(font: "RedHatText-Regular", size: 15, tracking: 0, line: 22)
    static let strong = OttoType(font: "RedHatText-Bold", size: 15, tracking: 0, line: 22)
    static let small = OttoType(font: "RedHatText-Medium", size: 13, tracking: 0, line: 18)

    func sized(_ points: CGFloat, line height: CGFloat) -> OttoType {
        OttoType(font: font, size: points, tracking: tracking, line: height)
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
        Text(words)
            .font(type.face)
            .monospacedDigit()
            .tracking(type.tracking * type.size)
            .lineSpacing(max(0, type.line - type.size * 1.2))
            .foregroundStyle(color)
    }
}
