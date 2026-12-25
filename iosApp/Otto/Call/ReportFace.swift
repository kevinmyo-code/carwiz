import OttoShared
import SwiftUI

struct ShownReport: Equatable {
    let type: FeedbackType
    let summary: String
    let state: ReportState

    static let sendWords = ReportCardView.Companion.shared.SEND_WORDS

    var open: Bool { state == ReportState.asking || state == ReportState.sending }

    var stateWord: String {
        switch state {
        case ReportState.asking: Words.cardReportAsking
        case ReportState.sending: Words.reportSending
        case ReportState.sent: Words.cardReportSent
        case ReportState.saved: Words.cardReportSaved
        default: Words.cardReportNotSent
        }
    }

    var note: String? {
        switch state {
        case ReportState.asking, ReportState.sending: Words.cardReportGoesWith
        case ReportState.sent: Words.reportSentBody
        case ReportState.saved: Words.reportSavedBody
        default: nil
        }
    }
}

extension ShownReport {
    init(view: ReportCardView) {
        type = view.type
        summary = view.summary
        state = view.state
    }
}

struct ReportFace: View {
    let report: ShownReport
    let onSend: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(ReportIssueSheet.word(report.type), .label, color: OttoColors.muted)
            OttoText(report.summary, .heading)
                .fixedSize(horizontal: false, vertical: true)
            if let note = report.note {
                OttoText(note, .body, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            if report.open {
                SolidButton(text: report.state == ReportState.asking ? Words.send : Words.reportSending, enabled: report.state == ReportState.asking, action: onSend)
                    .environment(\.ottoSurface, .card)
            }
        }
    }
}
