import SwiftUI

struct CodesSection: View {
    let codes: CarCodes?

    var body: some View {
        Block(head: "Codes", spacing: 0) {
            if let codes {
                ForEach(Array(codes.rows.enumerated()), id: \.element.id) { index, row in
                    CodeRow(row: row, ruled: index > 0)
                }
                if codes.noCodes {
                    Quiet(text: "No codes.")
                }
                ForEach(codes.failures) { failure in
                    Quiet(text: CodesWords.failure(failure))
                }
            } else {
                Quiet(text: "Not scanned yet.")
            }
        }
    }
}

enum CodesWords {
    static func tag(_ kind: CarCodes.Kind) -> String {
        switch kind {
        case .stored:
            return "Stored"
        case .pending:
            return "Pending"
        case .permanent:
            return "Permanent"
        }
    }

    static func failure(_ failure: CarCodes.Failure) -> String {
        let word = tag(failure.kind).lowercased()
        return failure.noAnswer ? "The car gave no answer for \(word) codes." : "Could not read the \(word) codes. Scan again."
    }

    static let unknownMeaning = "No generic meaning. It may be a maker-specific code."
}

private struct CodeRow: View {
    let row: CarCodes.Row
    let ruled: Bool

    var body: some View {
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
                            Chip(text: CodesWords.tag(kind), tone: kind == .pending ? .neutral : .alert)
                        }
                    }
                }
                OttoText(row.meaning ?? CodesWords.unknownMeaning, .strong)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, OttoSpace.row)
            .accessibilityElement(children: .combine)
        }
    }
}

private struct Quiet: View {
    let text: String

    var body: some View {
        OttoText(text, .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.vertical, OttoSpace.tight)
    }
}
