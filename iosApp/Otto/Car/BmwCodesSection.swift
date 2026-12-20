import SwiftUI

struct BmwCodesSection: View {
    let codes: BmwCodes

    var body: some View {
        Block(head: "BMW engine codes", spacing: 0) {
            switch codes {
            case .read(let rows) where rows.isEmpty:
                Quiet(text: "No BMW engine codes.")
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
    static let failingNow = "Failing now"

    static func meaning(_ meaning: BmwCodes.Meaning) -> String {
        switch meaning {
        case .listed(let text, let bulletin):
            return "\(text.prefix(1).uppercased())\(text.dropFirst()). From BMW bulletin \(bulletin)."
        case .unlisted:
            return "A BMW engine code that Otto's list doesn't cover. Ask Otto what it means."
        }
    }

    static func problem(_ problem: BmwCodes.Problem) -> String {
        switch problem {
        case .adapterCannotAddress:
            return "This adapter can't reach the BMW engine computer."
        case .dmeSilent:
            return "The BMW engine computer didn't answer. BMWs built before March 2007 need a BMW cable."
        case .dmeRefused:
            return "The BMW engine computer refused to share its codes."
        case .notRead:
            return "Could not read the BMW engine codes. Scan again."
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
