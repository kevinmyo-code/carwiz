import SwiftUI

enum OttoMotion {
    static let arrive = 0.25
    static let leave = 0.15
    static let clear = 0.6
    static let checkDraws = 0.38
    static let loop = 1.8
    static let placeholderAfter = 0.3
    static let stagger = 0.07

    static let pageLeave = 0.09
    static let pageArriveAfter = 0.05

    static let callOpen = 0.38
    static let callClose = 0.32
    static let callRestAfter = 0.16

    static let wordLeave = 0.12
    static let wordArrive = 0.18
    static let wordArriveAfter = 0.08
    static let meterEase = 0.2
    static let ringPulse = 0.5
    static let ringPulses = 2.0
    static let listeningBreath = 1.6
    static let dialWind = 0.8
    static let dialRunBack = 1.0
    static let dialRest = 0.2
    static let dialReturn = 0.35

    static let glideAtMost = 1.0

    static let cardTurn = inAndOut(0.3)

    static func out(_ seconds: Double) -> Animation {
        .timingCurve(0, 0, 0.2, 1, duration: seconds)
    }

    static func inAndOut(_ seconds: Double) -> Animation {
        .timingCurve(0.4, 0, 0.2, 1, duration: seconds)
    }
}
