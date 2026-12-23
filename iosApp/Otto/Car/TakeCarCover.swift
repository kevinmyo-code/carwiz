import SwiftUI

struct TakeCarCover: ViewModifier {
    @ObservedObject var handover: HandoverModel
    let distanceSymbol: String
    let callLive: Bool
    let onAdded: (String) -> Void

    func body(content: Content) -> some View {
        ZStack {
            content
                .disabled(handover.taking != nil)
                .accessibilityHidden(handover.taking != nil)
            if let taking = handover.taking {
                TakeCarScreen(taking: taking, distanceSymbol: distanceSymbol, actions: handover.takeActions(callLive: callLive))
                    .modifier(PageMotion(turn: .forward, arrives: true))
            }
        }
        .onChange(of: handover.added, initial: true) { _, car in
            guard let car else { return }
            onAdded(car)
            handover.close()
        }
    }
}
