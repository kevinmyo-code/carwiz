import SwiftUI

struct CodeFactsBlocks: View {
    let facts: CodeFacts

    var body: some View {
        if case let .known(playbook, bulletins, ownerReports) = facts {
            if let playbook {
                PlaybookBlocks(playbook: playbook)
            } else {
                Block { Plain(text: Words.codeNoPlaybook) }
            }
            if !bulletins.isEmpty {
                FindingsBlock(head: Words.codeBulletins, findings: bulletins)
            }
            if !ownerReports.isEmpty {
                FindingsBlock(head: Words.codeOwnerReports, findings: ownerReports)
            }
        }
    }
}

private struct PlaybookBlocks: View {
    let playbook: CodeFacts.Playbook

    var body: some View {
        Block(head: Words.codeCauses, spacing: 0) {
            ForEach(Array(playbook.causes.enumerated()), id: \.offset) { index, cause in
                NumberedRow(number: index + 1, title: cause, ruled: index > 0)
            }
        }
        Block(head: Words.codeFix) {
            Plain(text: playbook.fix)
            OttoText(Words.codeFixCost(playbook.costLow, playbook.costHigh), .strong)
                .fixedSize(horizontal: false, vertical: true)
            if !playbook.alsoCovers.isEmpty {
                Muted(text: Words.codeAlsoCovers(playbook.alsoCovers.joined(separator: ", ")))
            }
        }
        if let test = playbook.test {
            SelfTestBlock(test: test)
        }
        if let misfire = playbook.misfire {
            Block(head: Words.cardMisfireLabel) {
                MisfireLayout(misfire: misfire)
            }
        }
        if let leaks = playbook.leaks {
            Block(head: Words.cardLeakLabel) {
                LeakHuntFace(engine: leaks.engine, sketch: leaks.sketch, caption: leaks.caption, spots: leaks.spots, sites: leaks.sites)
            }
        }
    }
}

private struct SelfTestBlock: View {
    let test: CodeFacts.SelfTest

    var body: some View {
        Block(head: Words.codeTest) {
            OttoText(test.name, .heading)
                .fixedSize(horizontal: false, vertical: true)
            TestStepRows(steps: test.steps)
            outcome
        }
    }

    @ViewBuilder
    private var outcome: some View {
        switch test.outcome {
        case let .cannotRun(why):
            Plain(text: why)
        case let .notWarm(coolant, warmAt):
            Plain(text: Words.codeTestNotWarm(coolant, warmAt))
        case let .stepsLeft(steps):
            Plain(text: Words.codeTestStepsLeft(steps))
        case let .verdict(banks):
            ForEach(Array(banks.enumerated()), id: \.offset) { _, bank in
                VStack(alignment: .leading, spacing: 0) {
                    Plain(text: bank.text)
                    Muted(text: bank.measured)
                }
            }
        }
    }
}

private struct FindingsBlock: View {
    let head: String
    let findings: [CodeFacts.Finding]

    var body: some View {
        Block(head: head, spacing: 0) {
            ForEach(Array(findings.enumerated()), id: \.offset) { index, finding in
                NumberedRow(number: nil, title: finding.text, detail: finding.source, ruled: index > 0)
            }
        }
    }
}
