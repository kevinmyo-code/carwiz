import SwiftUI

struct StateRow: View {
    let word: String
    let thinking: Bool

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: OttoSpace.row) {
                ZStack(alignment: .leading) {
                    ForEach(StateRow.liveWords, id: \.self) { live in
                        OttoText(live, .hero).hidden()
                    }
                    StateWord(word: word)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                CallDial(thinking: thinking)
            }
            StateWord(word: word)
        }
    }

    private static let liveWords = [Words.callRinging, Words.callListening, Words.callThinking, Words.callTalking]
}

private struct StateWord: View {
    let word: String
    @Environment(\.moves) private var moves

    var body: some View {
        ZStack(alignment: .leading) {
            OttoText(word, .hero, color: OttoColors.onCall)
                .transition(change)
                .id(word)
        }
        .modifier(FadesWithCall())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(word)
        .accessibilityAddTraits(.updatesFrequently)
    }

    private var change: AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .opacity.animation(OttoMotion.out(OttoMotion.wordArrive).delay(OttoMotion.wordArriveAfter)),
            removal: .leaving().animation(OttoMotion.out(OttoMotion.wordLeave))
        )
    }
}
