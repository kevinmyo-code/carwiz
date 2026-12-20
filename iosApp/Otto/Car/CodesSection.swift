import SwiftUI

struct CodesSection: View {
    let codes: CarCodes?
    let onOpen: (CarCodes.Row) -> Void

    var body: some View {
        Block(head: Words.codes, spacing: 0) {
            if let codes {
                ForEach(Array(codes.rows.enumerated()), id: \.element.id) { index, row in
                    CodeRow(row: row, ruled: index > 0, onOpen: { onOpen(row) })
                }
                if codes.noCodes {
                    Quiet(text: Words.noCodes)
                }
                ForEach(codes.failures) { failure in
                    Quiet(text: CodesWords.failure(failure))
                }
            } else {
                Quiet(text: Words.codesNotScanned)
            }
        }
    }
}

enum CodesWords {
    static func tag(_ kind: CarCodes.Kind) -> String {
        switch kind {
        case .stored:
            return Words.codeKindStored
        case .pending:
            return Words.codeKindPending
        case .permanent:
            return Words.codeKindPermanent
        }
    }

    static func failure(_ failure: CarCodes.Failure) -> String {
        let word = tag(failure.kind).lowercased()
        return failure.noAnswer ? Words.codesNoAnswer(word) : Words.codesFailed(word)
    }

    static func tone(_ kind: CarCodes.Kind) -> Chip.Tone {
        kind == .pending ? .neutral : .alert
    }

    static func makerListed(_ text: String, family: String) -> String {
        Words.codeMeaningMakerListed(text, family)
    }

    static let makerSpecificMeaning = Words.codeMeaningMakerSpecific

    static let unknownMeaning = Words.codeMeaningUnknown
}

private struct CodeRow: View {
    let row: CarCodes.Row
    let ruled: Bool
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            lines
        }
        .buttonStyle(.plain)
        .accessibilityHint("Opens the freeze frame")
    }

    private var lines: some View {
        VStack(spacing: 0) {
            if ruled {
                RowRule()
            }
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                HStack {
                    OttoText(row.code, .code)
                    Spacer()
                    HStack(spacing: OttoSpace.tight) {
                        ForEach(row.kinds, id: \.self) { kind in
                            Chip(text: CodesWords.tag(kind), tone: CodesWords.tone(kind))
                        }
                    }
                }
                OttoText(row.meaning, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, OttoSpace.row)
            .accessibilityElement(children: .combine)
        }
        .contentShape(Rectangle())
    }
}

struct Quiet: View {
    let text: String

    var body: some View {
        OttoText(text, .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.vertical, OttoSpace.tight)
    }
}
