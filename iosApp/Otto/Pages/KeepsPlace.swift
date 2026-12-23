import SwiftUI

final class ScrollPlace {
    private(set) var page: String?
    private(set) var down: CGFloat

    init(page: String? = nil, down: CGFloat = 0) {
        self.page = page
        self.down = down
    }

    func open(_ page: String) {
        guard page != self.page else { return }
        self.page = page
        down = 0
    }

    func moved(to down: CGFloat) {
        self.down = max(0, down)
    }
}

private enum Scrolled {
    static let space = "kept place"
    static let content = "kept content"
}

struct KeepsPlace<Content: View>: View {
    let page: String
    let place: ScrollPlace
    @ViewBuilder let content: Content
    @State private var restored = false

    var body: some View {
        GeometryReader { room in
            ScrollViewReader { scroller in
                ScrollView {
                    content
                        .frame(maxWidth: .infinity)
                        .background {
                            GeometryReader { whole in
                                Color.clear
                                    .onAppear { restore(with: scroller, hidden: whole.size.height - room.size.height) }
                                    .onChange(of: -whole.frame(in: .named(Scrolled.space)).minY) { _, down in
                                        if restored {
                                            place.moved(to: down)
                                        }
                                    }
                            }
                        }
                        .id(Scrolled.content)
                }
                .coordinateSpace(.named(Scrolled.space))
            }
        }
    }

    private func restore(with scroller: ScrollViewProxy, hidden: CGFloat) {
        place.open(page)
        if place.down > 0, hidden > 0 {
            scroller.scrollTo(Scrolled.content, anchor: UnitPoint(x: 0, y: min(place.down / hidden, 1)))
        }
        restored = true
    }
}
