import SwiftUI

struct RecallBlock: View {
    let recall: CarRecalls.Recall

    var body: some View {
        Block {
            OttoText(recall.part, .heading)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            if recall.parkIt {
                warning(Words.recallParkIt)
            }
            if recall.parkOutside {
                warning(Words.recallParkOutside)
            }
            part(Words.recallWrong, recall.defect)
            part(Words.recallRisk, recall.risk)
            part(Words.recallFix, recall.remedy)
            if recall.overTheAir {
                Plain(text: Words.recallOverTheAir)
            }
            VStack(alignment: .leading, spacing: 0) {
                Muted(text: Words.recallReported(CarLogWords.day(reported), recall.id))
                if !recall.filedUnder.isEmpty {
                    Muted(text: Words.recallFiledUnder(GarageWords.listed(recall.filedUnder)))
                }
            }
        }
    }

    private var reported: Date {
        guard let day = Calendar.gregorian.date(from: recall.reported) else {
            preconditionFailure("no date for \(recall.reported)")
        }
        return day
    }

    private func warning(_ text: String) -> some View {
        OttoText(text, .strong, color: OttoColors.fault)
            .fixedSize(horizontal: false, vertical: true)
    }

    private func part(_ label: String, _ text: String) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            OttoText(label, .label, color: OttoColors.muted)
            Plain(text: text)
        }
        .accessibilityElement(children: .combine)
    }
}

struct ComplaintsBlock: View {
    let total: Int
    let parts: [CarRecalls.ComplaintPart]

    var body: some View {
        Block(head: Words.complaints, spacing: 0) {
            Plain(text: total == 0 ? Words.complaintsNone : Words.complaintsTotal(total, total))
                .padding(.bottom, OttoSpace.tight)
            ForEach(Array(parts.enumerated()), id: \.offset) { index, part in
                NamedRow(name: part.part, line: part.counts, ruled: index > 0)
            }
        }
    }
}

private extension CarRecalls.ComplaintPart {
    var counts: String {
        var said = [Words.complaintsCount(complaints, complaints)]
        if crashes > 0 {
            said.append(Words.complaintsCrashes(crashes, crashes))
        }
        if fires > 0 {
            said.append(Words.complaintsFires(fires, fires))
        }
        if injuries > 0 {
            said.append(Words.complaintsInjuries(injuries, injuries))
        }
        if deaths > 0 {
            said.append(Words.complaintsDeaths(deaths, deaths))
        }
        return said.joined(separator: " · ")
    }
}
