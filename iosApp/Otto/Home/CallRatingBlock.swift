import OttoShared
import SwiftUI

struct CallRatingBlock: View {
    let question: PastCallsShown.RateAsk.Question
    let onRate: (CallRating) -> Void

    private struct Why {
        let why: BadCallWhy
        let word: String
    }

    private static let whys = [
        Why(why: BadCallWhy.misheard, word: Words.rateCallMisheard),
        Why(why: BadCallWhy.wrongdiagnosis, word: Words.rateCallWrongDiagnosis),
        Why(why: BadCallWhy.tooslow, word: Words.rateCallTooSlow),
        Why(why: BadCallWhy.somethingelse, word: Words.rateCallSomethingElse),
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            switch question {
            case .howItWent:
                HStack(spacing: OttoSpace.near) {
                    ask(Words.rateCall)
                    thumb(.thumbsUp, Words.rateCallGood) { onRate(CallRatingGood.shared) }
                    thumb(.thumbsDown, Words.rateCallBad) { onRate(CallRatingBad(why: BadCallWhy.notasked)) }
                    close(saving: CallRatingSkipped.shared)
                }
            case .whatWentWrong:
                HStack(spacing: OttoSpace.near) {
                    ask(Words.rateCallWhy)
                    close(saving: CallRatingBad(why: BadCallWhy.notsaid))
                }
                ChipFlow(spacing: OttoSpace.near) {
                    ForEach(CallRatingBlock.whys, id: \.word) { reason in
                        PickChip(text: reason.word, on: false) { onRate(CallRatingBad(why: reason.why)) }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.leading, OttoSpace.block)
        .padding([.top, .trailing, .bottom], OttoSpace.near)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .environment(\.ottoSurface, .card)
    }

    private func ask(_ words: String) -> some View {
        OttoText(words, .heading)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func thumb(_ icon: OttoIcon, _ label: String, action: @escaping () -> Void) -> some View {
        IconKey(icon: icon, label: label, action: action)
            .background(OttoColors.sunk, in: Circle())
    }

    private func close(saving rating: CallRating) -> some View {
        IconKey(icon: .close, label: Words.close) { onRate(rating) }
    }
}
