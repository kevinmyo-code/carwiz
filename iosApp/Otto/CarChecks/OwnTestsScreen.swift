import SwiftUI

struct OwnTestsScreen: View {
    let shown: OwnTests
    let canReadAgain: Bool
    let onReadAgain: () -> Void
    let onAdapter: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            BlocksPage(title: Words.ownTests, line: Words.ownTestsLine, onBack: onBack) {
                switch shown {
                case .reading:
                    WaitingBlock(text: Words.ownTestsReading)
                case .tooOld:
                    Block { Plain(text: Words.ownTestsOlderCar) }
                case .noneShared:
                    Block { Plain(text: Words.ownTestsNone) }
                case let .unavailable(why):
                    Block {
                        Plain(text: why)
                        if !canReadAgain {
                            TonalButton(text: Words.adapterTitle, action: onAdapter)
                        }
                    }
                case let .reported(report):
                    ReportBlocks(report: report)
                }
            }
            Foot {
                TonalButton(text: Words.ownTestsReadAgain, enabled: canReadAgain, action: onReadAgain)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct ReportBlocks: View {
    let report: OwnTests.Report

    var body: some View {
        if !report.cylinders.isEmpty || report.allCylinders != nil {
            MisfiresBlock(report: report)
        }
        if !report.tests.isEmpty {
            Block(head: Words.ownTestsSystem, spacing: 0) {
                ForEach(Array(report.tests.enumerated()), id: \.offset) { index, test in
                    SystemTestRow(test: test, ruled: index > 0)
                }
            }
        }
        if !report.notRead.isEmpty {
            Muted(text: Words.ownTestsNotRead(report.notRead.joined(separator: ", ")))
                .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
        }
    }
}

private struct MisfiresBlock: View {
    let report: OwnTests.Report

    var body: some View {
        Block(head: Words.ownTestsMisfires, spacing: 0) {
            ForEach(Array(report.cylinders.enumerated()), id: \.offset) { index, cylinder in
                NamedRow(name: Words.ownTestsCylinder(cylinder.number), line: cylinder.misfires.line, ruled: index > 0)
            }
            if let all = report.allCylinders {
                NamedRow(name: Words.ownTestsAllCylinders, line: all.line, ruled: !report.cylinders.isEmpty)
            }
        }
    }
}

private struct SystemTestRow: View {
    let test: OwnTests.SystemTest
    let ruled: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if ruled {
                RowRule()
            }
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                SidesOrStacked(leading: OttoText(test.name, .heading), trailing: OttoText(test.outcome.word, .label, color: ink))
                Muted(text: test.monitor)
                if test.outcome != .notRunYet {
                    figure
                }
            }
            .padding(.vertical, OttoSpace.row)
        }
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder
    private var figure: some View {
        let value = OttoText(test.figure, .strong, color: ink)
        if let limit = test.limit {
            SidesOrStacked(leading: value, trailing: OttoText(limit, .small, color: OttoColors.muted))
        } else {
            value
        }
    }

    private var ink: Color {
        test.outcome == .failed ? OttoColors.fault : OttoColors.ink
    }
}

private struct SidesOrStacked: View {
    let leading: OttoText
    let trailing: OttoText

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: OttoSpace.near) {
                leading
                Spacer(minLength: OttoSpace.near)
                trailing
            }
            VStack(alignment: .leading, spacing: 0) {
                leading
                trailing
            }
        }
    }
}

private extension OwnTests.Misfires {
    var line: String {
        let counts = [thisDrive.map { Words.ownTestsThisDrive($0) }, lastTen.map { Words.ownTestsLastTen($0) }].compactMap { $0 }
        return counts.isEmpty ? Words.ownTestsNotCounted : counts.joined(separator: " · ")
    }
}

private extension OwnTests.SystemTest {
    var limit: String? {
        switch (lowest, highest) {
        case let (lowest?, highest?): Words.ownTestsLimits(lowest, highest)
        case let (lowest?, nil): Words.ownTestsLowest(lowest)
        case let (nil, highest?): Words.ownTestsHighest(highest)
        case (nil, nil): nil
        }
    }
}

private extension OwnTests.Outcome {
    var word: String {
        switch self {
        case .failed: Words.ownTestsFailed
        case .passedCloseToLimit: Words.ownTestsClose
        case .passedWithMargin, .passedWithNoLimit: Words.ownTestsPassed
        case .notRunYet: Words.ownTestsNotRun
        }
    }
}
