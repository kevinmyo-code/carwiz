import SwiftUI

enum TextSizeLimit {
    static let app = DynamicTypeSize.xxxLarge
    static let home = DynamicTypeSize.xxLarge
}

extension View {
    func oneLine() -> some View {
        lineLimit(1)
            .minimumScaleFactor(0.7)
    }
}
