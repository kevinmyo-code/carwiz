import SwiftUI

struct PastTranscript: View {
    let lines: [PastCallsShown.Line]

    @State private var scrolled = false

    var body: some View {
        ScrollView {
            LazyVStack(spacing: OttoSpace.apart) {
                ForEach(lines) { line in
                    ChatLine(fromUser: line.fromUser, speaker: line.label, text: line.text)
                }
            }
            .padding(.horizontal, OttoSpace.row)
            .padding(.vertical, OttoSpace.gutter)
            .background {
                GeometryReader { proxy in
                    Color.clear.preference(key: ScrolledDown.self, value: proxy.frame(in: .named(PastTranscript.space)).minY < 0)
                }
            }
        }
        .coordinateSpace(.named(PastTranscript.space))
        .onPreferenceChange(ScrolledDown.self) { scrolled = $0 }
        .mask {
            VStack(spacing: 0) {
                LinearGradient(colors: [scrolled ? .clear : .black, .black], startPoint: .top, endPoint: .bottom)
                    .frame(height: PastTranscript.fade)
                Color.black
            }
        }
        .frame(maxHeight: .infinity)
    }

    private static let space = "past-transcript"
    private static let fade: CGFloat = 24
}

private struct ScrolledDown: PreferenceKey {
    static let defaultValue = false

    static func reduce(value: inout Bool, nextValue: () -> Bool) {
        value = value || nextValue()
    }
}
