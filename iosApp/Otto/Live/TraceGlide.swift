import Foundation

struct TraceGlide {
    let trace: [LiveShown.TracePoint]
    let since: Date
    private let starts: [LiveShown.TracePoint]
    private let lasts: Double

    init(resting trace: [LiveShown.TracePoint], at now: Date) {
        self.init(trace: trace, since: now, starts: trace, lasts: 0)
    }

    private init(trace: [LiveShown.TracePoint], since: Date, starts: [LiveShown.TracePoint], lasts: Double) {
        self.trace = trace
        self.since = since
        self.starts = starts
        self.lasts = lasts
    }

    var restsAt: Date {
        since.addingTimeInterval(lasts)
    }

    func changed(to next: [LiveShown.TracePoint], at now: Date, windowSeconds: Double) -> TraceGlide {
        guard next.count > 1, let added = added(in: next, windowsPassed: now.timeIntervalSince(since) / windowSeconds) else { return TraceGlide(resting: next, at: now) }
        let shown = points(at: now)
        let starts = next.indices.map { index -> LiveShown.TracePoint in
            let before = shown.count - next.count + added + index
            guard shown.indices.contains(before) else { return index == next.count - 1 ? shown[shown.count - 1] : next[index] }
            return shown[before]
        }
        let gap = (next[next.count - 1].x - next[next.count - 2].x) * windowSeconds
        return TraceGlide(trace: next, since: now, starts: starts, lasts: min(max(gap, 0), OttoMotion.glideAtMost))
    }

    func points(at now: Date) -> [LiveShown.TracePoint] {
        let share = lasts > 0 ? min(max(now.timeIntervalSince(since) / lasts, 0), 1) : 1
        guard share < 1 else { return trace }
        return zip(starts, trace).map { start, end in
            guard let from = start.y, let to = end.y else { return end }
            return LiveShown.TracePoint(x: start.x + (end.x - start.x) * share, y: from + (to - from) * share)
        }
    }

    private func added(in next: [LiveShown.TracePoint], windowsPassed: Double) -> Int? {
        guard let newest = trace.last else { return nil }
        guard trace.count > 1 else { return next.count - trace.count == 1 ? 1 : nil }
        let gap = newest.x - trace[trace.count - 2].x
        let fits = (0...1).filter { added in
            let last = next.count - 1 - added
            return last > 0 && abs(next[last].x - next[last - 1].x - gap) < TraceGlide.sameGap
        }
        return fits.min { abs(newest.x - next[next.count - 1 - $0].x - windowsPassed) < abs(newest.x - next[next.count - 1 - $1].x - windowsPassed) }
    }

    private static let sameGap = 1e-9
}
