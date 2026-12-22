import Foundation

struct DialTurn {
    let thinking: Bool
    let since: Date
    let from: Double

    static func atRest(at now: Date) -> DialTurn {
        DialTurn(thinking: false, since: now, from: 0)
    }

    var restsAt: Date? {
        thinking ? nil : since.addingTimeInterval(OttoMotion.dialReturn)
    }

    func changed(thinking next: Bool, at now: Date) -> DialTurn {
        DialTurn(thinking: next, since: now, from: angle(at: now))
    }

    func angle(at now: Date) -> Double {
        let seconds = max(0, now.timeIntervalSince(since))
        guard thinking else {
            return from * (1 - FastOutSlowIn.value(seconds / OttoMotion.dialReturn))
        }
        let place = seconds.truncatingRemainder(dividingBy: DialTurn.turnLasts)
        if place < OttoMotion.dialWind {
            let start = seconds < DialTurn.turnLasts ? from : 0
            return start + (DialTurn.wound - start) * FastOutSlowIn.value(place / OttoMotion.dialWind)
        }
        return DialTurn.wound * (1 - FastOutSlowIn.value((place - OttoMotion.dialWind) / OttoMotion.dialRunBack))
    }

    private static let wound = 170.0
    private static let turnLasts = OttoMotion.dialWind + OttoMotion.dialRunBack + OttoMotion.dialRest
}
