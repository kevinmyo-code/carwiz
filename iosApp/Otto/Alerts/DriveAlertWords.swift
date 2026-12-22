import OttoShared

struct DriveAlertWords {
    let title: String
    let text: String
}

extension DriveAlertWords {
    init(_ alert: DriveAlertView) {
        if let code = alert as? NewCodeAlertView {
            title = code.pending ? Words.driveAlertPendingCode(code.code) : Words.driveAlertCode(code.code)
            text = CarCodes.meaning(code.meaning)
        } else if let several = alert as? NewCodesAlertView {
            title = Words.driveAlertCodes(several.codes.count)
            text = several.codes.joined(separator: ", ")
        } else if let hot = alert as? HotEngineAlertView {
            title = Words.driveAlertHot
            text = Words.driveAlertHotText(hot.coolant)
        } else if let moved = alert as? TrimMovedAlertView {
            title = Words.driveAlertTrimMoved
            text = Words.driveAlertTrimMovedText(moved.bank, moved.from, moved.to)
        } else if let total = alert as? TrimTotalAlertView {
            title = Words.driveAlertTrimTotal(total.total)
            text = total.lean ? Words.driveAlertTrimLeanText(total.bank) : Words.driveAlertTrimRichText(total.bank)
        } else {
            guard alert is CarSilentAlertView else {
                preconditionFailure("no words for \(alert)")
            }
            title = Words.driveAlertSilent
            text = Words.driveAlertSilentText
        }
    }
}
