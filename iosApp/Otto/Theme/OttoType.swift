import SwiftUI

struct OttoType {
    let font: String
    let size: CGFloat
    let tracking: CGFloat
    let line: CGFloat
    let style: Font.TextStyle

    static let hero = OttoType(font: "RedHatDisplay-Black", size: 48, tracking: -0.03, line: 50, style: .largeTitle)
    static let figure = OttoType(font: "RedHatDisplay-Black", size: 40, tracking: -0.02, line: 42, style: .largeTitle)
    static let state = OttoType(font: "RedHatDisplay-Black", size: 34, tracking: -0.02, line: 38, style: .largeTitle)
    static let title = OttoType(font: "RedHatDisplay-ExtraBold", size: 30, tracking: -0.02, line: 34, style: .title)
    static let subtitle = OttoType(font: "RedHatDisplay-ExtraBold", size: 22, tracking: -0.01, line: 28, style: .title2)
    static let heading = OttoType(font: "RedHatDisplay-Bold", size: 17, tracking: 0, line: 23, style: .headline)
    static let button = OttoType(font: "RedHatDisplay-Bold", size: 16, tracking: 0, line: 22, style: .callout)
    static let label = OttoType(font: "RedHatDisplay-Bold", size: 14, tracking: 0, line: 20, style: .subheadline)
    static let code = OttoType(font: "RedHatMono-Bold", size: 19, tracking: 0, line: 24, style: .title3)
    static let speech = OttoType(font: "RedHatText-Medium", size: 16, tracking: 0, line: 23, style: .callout)
    static let lead = OttoType(font: "RedHatText-Regular", size: 16, tracking: 0, line: 23, style: .callout)
    static let body = OttoType(font: "RedHatText-Regular", size: 15, tracking: 0, line: 22, style: .subheadline)
    static let strong = OttoType(font: "RedHatText-Bold", size: 15, tracking: 0, line: 22, style: .subheadline)
    static let small = OttoType(font: "RedHatText-Medium", size: 13, tracking: 0, line: 18, style: .footnote)

    func sized(_ points: CGFloat, line height: CGFloat, style: Font.TextStyle? = nil) -> OttoType {
        OttoType(font: font, size: points, tracking: tracking, line: height, style: style ?? self.style)
    }

    var face: Font {
        .custom(font, size: size, relativeTo: style)
    }
}

struct OttoText: View {
    let words: String
    let type: OttoType
    var color: Color = OttoColors.ink
    @ScaledMetric private var size: CGFloat

    init(_ words: String, _ type: OttoType, color: Color = OttoColors.ink) {
        self.words = words
        self.type = type
        self.color = color
        _size = ScaledMetric(wrappedValue: type.size, relativeTo: type.style)
    }

    var body: some View {
        Text(words)
            .font(type.face)
            .monospacedDigit()
            .tracking(type.tracking * size)
            .lineSpacing(max(0, type.line * size / type.size - size * 1.2))
            .foregroundStyle(color)
    }
}
