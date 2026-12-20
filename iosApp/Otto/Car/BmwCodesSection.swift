import SwiftUI

struct BmwCodesSection: View {
    let codes: BmwCodes

    var body: some View {
        Block(head: Words.bmwCodes, spacing: 0) {
            switch codes {
            case .read(let rows) where rows.isEmpty:
                Quiet(text: Words.noBmwCodes)
            case .read(let rows):
                ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                    BmwCodeRow(row: row, ruled: index > 0)
                }
            case .notRead(let problem):
                Quiet(text: BmwCodesWords.problem(problem))
            }
        }
    }
}

enum BmwCodesWords {
    static let failingNow = Words.bmwFailingNow

    static func meaning(_ meaning: BmwCodes.Meaning) -> String {
        switch meaning {
        case .listed(let text, let bulletin):
            return Words.bmwCodeListed("\(text.prefix(1).uppercased())\(text.dropFirst())", bulletin)
        case .unlisted:
            return Words.bmwCodeUnlisted
        }
    }

    static func problem(_ problem: BmwCodes.Problem) -> String {
        switch problem {
        case .adapterCannotAddress:
            return Words.bmwCodesCannotAddress
        case .dmeSilent:
            return Words.bmwCodesDmeSilent
        case .dmeRefused:
            return Words.bmwCodesDmeRefused
        case .notRead:
            return Words.bmwCodesFailed
        }
    }
}

private struct BmwCodeRow: View {
    let row: BmwCodes.Row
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
                    if row.failingNow {
                        Chip(text: BmwCodesWords.failingNow, tone: .alert)
                    }
                }
                OttoText(BmwCodesWords.meaning(row.meaning), .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, OttoSpace.row)
            .accessibilityElement(children: .combine)
        }
    }
}
