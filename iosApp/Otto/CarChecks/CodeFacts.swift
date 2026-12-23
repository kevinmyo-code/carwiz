import OttoShared

enum CodeFacts {
    case loading
    case known(playbook: Playbook?, bulletins: [Finding], ownerReports: [Finding])

    struct Playbook {
        let causes: [String]
        let fix: String
        let costLow: Int
        let costHigh: Int
        let alsoCovers: [String]
        var test: SelfTest? = nil
        var misfire: ShownMisfire? = nil
        var leaks: LeakHunt? = nil
    }

    struct Finding {
        let text: String
        let source: String
    }

    struct SelfTest {
        let name: String
        let steps: [ShownStep]
        let outcome: Outcome
    }

    enum Outcome {
        case cannotRun(String)
        case notWarm(coolant: String, warmAt: String)
        case stepsLeft(Int)
        case verdict([BankVerdict])
    }

    struct BankVerdict {
        let text: String
        let measured: String
    }

    struct LeakHunt {
        let engine: String
        let sketch: ShownSketch
        let caption: String
        let spots: [ShownSpot]
        let sites: [String]
    }
}

extension CodeFacts {
    init(view: CodeFactsView) {
        guard let known = view as? CodeFactsKnownView else {
            self = .loading
            return
        }
        self = .known(
            playbook: known.playbook.map(Playbook.init(view:)),
            bulletins: known.bulletins.map(Finding.init(view:)),
            ownerReports: known.ownerReports.map(Finding.init(view:))
        )
    }
}

private extension CodeFacts.Playbook {
    init(view: PlaybookView) {
        self.init(
            causes: view.causes,
            fix: view.fix,
            costLow: Int(view.costLowUsd),
            costHigh: Int(view.costHighUsd),
            alsoCovers: view.alsoCovers,
            test: view.test.map(CodeFacts.SelfTest.init(view:)),
            misfire: view.misfire.map { ShownMisfire($0.look) },
            leaks: view.leaks.map(CodeFacts.LeakHunt.init(view:))
        )
    }
}

private extension CodeFacts.Finding {
    init(view: BulletinView) {
        self.init(text: view.finding, source: view.source)
    }
}

private extension CodeFacts.SelfTest {
    init(view: CodeTestView) {
        self.init(name: view.name, steps: view.steps.map(ShownStep.init), outcome: CodeFacts.Outcome(view: view.outcome))
    }
}

private extension CodeFacts.Outcome {
    init(view: CodeTestOutcomeView) {
        if let cannotRun = view as? CodeTestCannotRunView {
            self = .cannotRun(cannotRun.why)
        } else if let notWarm = view as? CodeTestNotWarmView {
            self = .notWarm(coolant: notWarm.coolant, warmAt: notWarm.warmAt)
        } else if let stepsLeft = view as? CodeTestStepsLeftView {
            self = .stepsLeft(Int(stepsLeft.steps))
        } else {
            guard let verdict = view as? CodeTestVerdictView else {
                preconditionFailure("no case for \(view)")
            }
            self = .verdict(verdict.banks.map { CodeFacts.BankVerdict(text: $0.verdict, measured: $0.measured) })
        }
    }
}

private extension CodeFacts.LeakHunt {
    init(view: LeakHuntCardView) {
        self.init(engine: view.engine, sketch: ShownSketch(view.sketch), caption: view.caption, spots: view.spots.map(ShownSpot.init), sites: view.sites)
    }
}
