import OttoShared
import SwiftUI

struct FixProblem: Identifiable {
    let code: String
    let shown: String
    let kinds: [FixKind]

    var id: String { code }
}

struct FixKind: Identifiable {
    let wire: String
    let shown: String

    var id: String { wire }
}

struct FixChoice: View {
    let problems: [FixProblem]
    @Binding var entry: LogbookEntry

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(Words.logbookFixProblem, .label, color: OttoColors.muted)
            ChipFlow(spacing: OttoSpace.near) {
                PickChip(text: Words.logbookFixNone, on: picked == nil) { pick(nil) }
                ForEach(problems) { problem in
                    PickChip(text: problem.shown, on: problem.code == picked?.code) { pick(problem) }
                }
            }
            if let picked {
                OttoText(Words.logbookFixKind, .label, color: OttoColors.muted)
                ChipFlow(spacing: OttoSpace.near) {
                    ForEach(picked.kinds) { kind in
                        PickChip(text: kind.shown, on: kind.wire == entry.fixKind) { entry.fixKind = kind.wire }
                    }
                }
            }
        }
    }

    private var picked: FixProblem? {
        problems.first { $0.code == entry.fixCode }
    }

    private func pick(_ problem: FixProblem?) {
        entry.fixCode = problem?.code
        entry.fixKind = nil
    }
}

extension FixProblem {
    init(view: FixProblemView) {
        self.init(code: view.code, shown: view.shown, kinds: view.kinds.map { FixKind(wire: $0.wire, shown: $0.shown) })
    }
}
