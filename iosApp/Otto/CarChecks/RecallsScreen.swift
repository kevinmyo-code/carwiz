import SwiftUI

struct RecallsScreen: View {
    let vehicle: String
    let shown: CarRecalls
    let onTryAgain: () -> Void
    let onEditDetails: () -> Void
    let onBack: () -> Void

    var body: some View {
        BlocksPage(title: Words.recalls, line: vehicle, onBack: onBack) {
            switch shown {
            case .loading:
                WaitingBlock(text: Words.recallsLoading)
            case let .detailsNeeded(missing):
                NoRecordsBlock(text: GarageWords.needed(missing), button: Words.editDetails, action: onEditDetails)
            case let .notMatched(vehicle):
                Block { Plain(text: Words.recallsNotMatched(vehicle)) }
            case .unavailable:
                NoRecordsBlock(text: Words.recallsUnavailable, button: Words.tryAgain, action: onTryAgain)
            case let .found(records):
                RecallCountBlock(records: records)
                ForEach(records.recalls) { RecallBlock(recall: $0) }
                ComplaintsBlock(total: records.complaints, parts: records.complaintParts)
                Muted(text: Words.recallsSource(CarLogWords.day(records.read)))
                    .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
            }
        }
    }
}

private struct NoRecordsBlock: View {
    let text: String
    let button: String
    let action: () -> Void

    var body: some View {
        Block {
            Plain(text: text)
            TonalButton(text: button, action: action)
        }
    }
}

private struct RecallCountBlock: View {
    let records: CarRecalls.Records
    @Environment(\.openURL) private var openURL

    var body: some View {
        Block {
            OttoText(none ? Words.recallsNone : Words.recallsCount(records.recalls.count), .state)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            Plain(text: none ? Words.recallsNoneLine : Words.recallsNotEveryCar)
            if records.stale {
                Muted(text: Words.recallsStale(CarLogWords.day(records.read)))
            }
            TonalButton(text: Words.recallsCheckVin) { openURL(RecallCountBlock.vinCheck) }
        }
    }

    private var none: Bool {
        records.recalls.isEmpty
    }

    private static let vinCheck = URL(string: "https://www.nhtsa.gov/recalls")!
}
