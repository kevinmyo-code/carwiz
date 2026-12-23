import SwiftUI

private enum FadingSpace {
    static let name = "fading scroll"
}

struct FadingScroll<Content: View>: View {
    @ViewBuilder let content: Content
    @State private var room = CGFloat.infinity
    @State private var moreBelow = false

    var body: some View {
        ScrollView {
            content
                .background {
                    GeometryReader { whole in
                        Color.clear
                            .onChange(of: whole.frame(in: .named(FadingSpace.name)).maxY > room + 1, initial: true) { _, more in
                                moreBelow = more
                            }
                    }
                }
        }
        .coordinateSpace(.named(FadingSpace.name))
        .background {
            GeometryReader { shown in
                Color.clear
                    .onChange(of: shown.size.height, initial: true) { _, height in
                        room = height
                    }
            }
        }
        .overlay(alignment: .bottom) {
            if moreBelow {
                LinearGradient(colors: [OttoColors.card.opacity(0), OttoColors.card], startPoint: .top, endPoint: .bottom)
                    .frame(height: OttoSize.fadeBelow)
                    .allowsHitTesting(false)
            }
        }
    }
}
