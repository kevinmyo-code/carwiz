import Foundation

enum MeterMotion {
    case ringing
    case talking
    case listening
    case thinking
    case still

    var lasts: Double? {
        switch self {
        case .ringing: OttoMotion.ringPulse * OttoMotion.ringPulses
        case .still: OttoMotion.meterEase
        case .talking, .listening, .thinking: nil
        }
    }
}

struct MeterLevels {
    let motion: MeterMotion
    let since: Date
    let from: [Double]?
    let dim: Double

    init(_ motion: MeterMotion, since: Date, from: [Double]? = nil, dim: Double = MeterLevels.dimOnJade) {
        self.motion = motion
        self.since = since
        self.from = from
        self.dim = dim
    }

    var restsAt: Date? {
        motion.lasts.map(since.addingTimeInterval)
    }

    func changed(to next: MeterMotion, at now: Date) -> MeterLevels {
        MeterLevels(next, since: now, from: (0..<MeterLevels.segments).map { level($0, at: now) }, dim: dim)
    }

    func level(_ segment: Int, at now: Date) -> Double {
        let seconds = max(0, now.timeIntervalSince(since))
        let going = moving(segment, after: seconds)
        guard let from, seconds < OttoMotion.meterEase else { return going }
        return from[segment] + (going - from[segment]) * FastOutSlowIn.value(seconds / OttoMotion.meterEase)
    }

    func still(_ segment: Int) -> Double {
        switch motion {
        case .talking: segment < MeterLevels.talkingLit ? 1 : dim
        case .listening: MeterLevels.listeningSegments.contains(segment) ? 1 : dim
        case .thinking: MeterLevels.thinkingSegments.contains(segment) ? 1 : dim
        case .ringing, .still: dim
        }
    }

    private func moving(_ segment: Int, after seconds: Double) -> Double {
        switch motion {
        case .ringing:
            guard seconds < OttoMotion.ringPulse * OttoMotion.ringPulses else { return dim }
            return swing(from: dim, seconds, lasting: OttoMotion.ringPulse)
        case .talking:
            let beat = MeterLevels.beatMillis(segment)
            return swing(from: MeterLevels.talkingFloor, seconds + Double(segment * 389 % beat) / 1000, lasting: Double(beat) / 1000)
        case .listening:
            guard MeterLevels.listeningSegments.contains(segment) else { return dim }
            return swing(from: dim, seconds, lasting: OttoMotion.listeningBreath)
        case .thinking:
            let offEdge = MeterLevels.sweepWidth + 0.5
            let sweep = seconds.truncatingRemainder(dividingBy: OttoMotion.loop) / OttoMotion.loop
            let centre = sweep * (Double(MeterLevels.segments - 1) + 2 * offEdge) - offEdge
            return abs(Double(segment) - centre) <= MeterLevels.sweepWidth ? 1 : dim
        case .still:
            return dim
        }
    }

    private func swing(from floor: Double, _ seconds: Double, lasting: Double) -> Double {
        let place = seconds.truncatingRemainder(dividingBy: lasting) / lasting * 2
        return floor + (1 - floor) * FastOutSlowIn.value(place < 1 ? place : 2 - place)
    }

    private static func beatMillis(_ segment: Int) -> Int {
        800 + segment * 211 % 501
    }

    static let segments = 24
    static let dimOnJade = 0.3
    static let dimOnPage = 0.16
    private static let talkingFloor = 0.2
    private static let talkingLit = 15
    private static let sweepWidth = 1.0
    private static let listeningSegments = 9...14
    private static let thinkingSegments: Set<Int> = [4, 12, 20]
}
