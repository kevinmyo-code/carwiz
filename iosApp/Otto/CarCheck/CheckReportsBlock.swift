import SwiftUI

struct CheckReportsBlock: View {
    let reports: CheckShown.Reports
    let onAgain: () -> Void

    var body: some View {
        Block(head: Words.checkReports(reports.cars), spacing: 0) {
            switch reports.answer {
            case let .found(recalls, complaints):
                FactRow(name: Words.checkRecallsRow, value: String(recalls))
                ForEach(complaints) { complaint in
                    FactRow(name: complaint.part, value: CheckWords.complaints(complaint.count))
                }
                if recalls > 0 {
                    Quiet(text: Words.checkRecallsSome)
                }
            case let .looking(car):
                Quiet(text: Words.checkLookingLine(car))
            case .notListed:
                Quiet(text: Words.checkReportsMissing)
            case .failed:
                Quiet(text: Words.checkReportsFailed)
                TextButton(text: Words.tryAgain, action: onAgain)
                    .padding(.leading, -OttoSpace.row)
            }
        }
    }
}

struct BeforeYouPayBlock: View {
    let sites: [CheckShown.Site]
    @Environment(\.openURL) private var openURL

    var body: some View {
        Block(head: Words.checkBeforePay, spacing: 0) {
            ForEach(Array(sites.enumerated()), id: \.element.id) { index, site in
                OpenPageRow(name: CheckWords.record(site.name), line: CheckWords.site(site.name), ruled: index > 0) { openURL(site.url) }
            }
            Quiet(text: Words.checkSiteNote)
        }
    }
}
