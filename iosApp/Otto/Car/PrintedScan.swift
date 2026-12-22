struct PrintedScan {
    struct Reading {
        let name: String
        let value: String
    }

    enum Row {
        case code(String, meaning: String, tag: String?)
        case reading(Reading)
        case line(String)

        var asReading: Reading? {
            guard case let .reading(reading) = self else { return nil }
            return reading
        }
    }

    struct Section {
        let head: String
        var note: String?
        let rows: [Row]
    }

    let label: String
    let model: String
    let facts: [String]
    let source: String
    let sections: [Section]
}

extension PrintedScan {
    init(car: GarageShown.Car, scan: SharedScan, symbol: String) {
        label = Words.shareScanPageLabel
        model = ShareLogbookWords.model(car)
        let known: [String?] = [
            car.about.details.engine.map(AboutCarWords.engine),
            ShareLogbookWords.vinLine(scan.vin),
            scan.odometer.map { ShareScanWords.mileage($0, symbol: symbol) },
            Words.shareScanScanned(ShareScanWords.moment(scan.scanned)),
        ]
        facts = known.compactMap { $0 }
        source = Words.shareScanSource
        let shown: [Section?] = [
            PrintedScan.codes(scan),
            scan.bmw.map(PrintedScan.bmw),
            PrintedScan.frame(scan.frame),
            PrintedScan.monitors(scan.readiness),
            PrintedScan.guesses(scan.guesses),
        ]
        sections = shown.compactMap { $0 }
    }

    private static func codes(_ scan: SharedScan) -> Section {
        var rows = [Row.reading(Reading(name: Words.shareScanLight, value: ShareScanWords.light(scan.readiness)))]
        rows += scan.codes.map { Row.code($0.code, meaning: $0.meaning, tag: $0.kinds.map(CodesWords.tag).joined(separator: ", ")) }
        if scan.noCodes {
            rows.append(.line(Words.noCodes))
        }
        rows += scan.codesNotRead.map { Row.line(ShareScanWords.failure($0)) }
        if let lastClear = scan.lastClear {
            rows.append(.line(Words.shareScanLastClear(ShareScanWords.moment(lastClear))))
        }
        return Section(head: Words.codes, rows: rows)
    }

    private static func bmw(_ codes: BmwCodes) -> Section {
        let rows: [Row] = switch codes {
        case let .read(read) where read.isEmpty: [.line(Words.noBmwCodes)]
        case let .read(read): read.map { Row.code($0.code, meaning: ShareScanWords.bmwMeaning($0.meaning), tag: $0.failingNow ? Words.bmwFailingNow : nil) }
        case let .notRead(problem): [.line(ShareScanWords.bmwProblem(problem))]
        }
        return Section(head: Words.bmwCodes, rows: rows)
    }

    private static func frame(_ frame: SharedScan.Frame) -> Section {
        switch frame {
        case let .stored(code, sheet):
            Section(
                head: Words.shareScanFrame(code),
                note: Words.shareScanFrameRead(code, ShareScanWords.moment(sheet.read)),
                rows: sheet.rows.map { Row.reading(Reading(name: $0.name, value: ShareScanWords.figure($0))) }
            )
        case .noneStored:
            Section(head: Words.freezeFrameTitle, rows: [.line(Words.shareScanNoFrame)])
        case .notRead:
            Section(head: Words.freezeFrameTitle, rows: [.line(Words.shareScanFrameNotRead)])
        }
    }

    private static func monitors(_ readiness: SharedScan.Readiness?) -> Section {
        guard let readiness else {
            return Section(head: Words.shareScanMonitors, rows: [.line(Words.shareScanMonitorsNotRead)])
        }
        guard !readiness.monitors.isEmpty else {
            return Section(head: Words.shareScanMonitors, rows: [.line(Words.shareScanNoMonitors)])
        }
        return Section(head: Words.shareScanMonitors, rows: readiness.monitors.map { row in
            Row.reading(Reading(name: ReadingsWords.monitor(row.monitor), value: row.ready ? Words.monitorComplete : Words.monitorIncomplete))
        })
    }

    private static func guesses(_ guesses: [SharedScan.Guess]) -> Section? {
        guard !guesses.isEmpty else { return nil }
        return Section(head: Words.shareScanGuessHead, note: Words.shareScanGuessNote, rows: guesses.map { guess in
            Row.code(guess.codes.joined(separator: ", "), meaning: Words.shareScanGuessOrder(guess.repairs.joined(separator: ", ")), tag: CarLogWords.day(guess.call))
        })
    }
}
