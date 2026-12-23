import SwiftUI

struct CodeHero: View {
    let code: CarCodes.Row

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            ViewThatFits(in: .horizontal) {
                HStack {
                    name
                    Spacer(minLength: OttoSpace.near)
                    kinds
                        .layoutPriority(1)
                }
                VStack(alignment: .leading, spacing: OttoSpace.tight) {
                    name
                    kinds
                }
            }
            OttoText(code.meaning, .strong, color: ink)
                .fixedSize(horizontal: false, vertical: true)
            if case let .saved(sheet) = code.frame {
                OttoText(FreezeFrameWords.read(sheet), .body, color: ink)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(OttoSpace.block)
        .background(loud ? OttoColors.alert : OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .accessibilityElement(children: .combine)
    }

    private var name: some View {
        OttoText(code.code, OttoType.code.sized(40, line: 44, style: .largeTitle), color: ink)
    }

    private var kinds: some View {
        HStack(spacing: OttoSpace.tight) {
            ForEach(code.kinds, id: \.self) { kind in
                Chip(text: CodesWords.tag(kind), tone: CodesWords.tone(kind) == .alert ? .onAlert : CodesWords.tone(kind))
            }
        }
    }

    private var loud: Bool {
        code.kinds.contains { CodesWords.tone($0) == .alert }
    }

    private var ink: Color {
        loud ? OttoColors.onAlert : OttoColors.ink
    }
}
