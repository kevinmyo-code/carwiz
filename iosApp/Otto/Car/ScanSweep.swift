import SwiftUI

struct ScanSweep: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var since = Date()

    var body: some View {
        TimelineView(.animation(paused: reduceMotion)) { context in
            let place = reduceMotion ? ScanSweep.stillPlace : ScanSweep.place(after: context.date.timeIntervalSince(since))
            let barAt = ScanSweep.carSize * place
            ZStack(alignment: .leading) {
                Punched(icon: .car, size: ScanSweep.carSize)
                    .foregroundStyle(OttoColors.segmentOff)
                Punched(icon: .car, size: ScanSweep.carSize)
                    .foregroundStyle(OttoColors.scan)
                    .mask(alignment: .leading) { Rectangle().frame(width: barAt) }
                Capsule()
                    .fill(OttoColors.scan)
                    .frame(width: ScanSweep.barWidth, height: ScanSweep.height)
                    .offset(x: barAt - ScanSweep.barWidth / 2)
            }
            .frame(width: ScanSweep.carSize, height: ScanSweep.height)
            .frame(maxWidth: .infinity)
        }
        .accessibilityHidden(true)
    }

    private static func place(after seconds: TimeInterval) -> Double {
        let passes = (seconds / passLength).truncatingRemainder(dividingBy: 2)
        return FastOutSlowIn.value(passes < 1 ? passes : 2 - passes)
    }

    private static let passLength = 1.8
    private static let stillPlace = 0.5
    private static let height: CGFloat = 88
    private static let carSize: CGFloat = 120
    private static let barWidth: CGFloat = 4
}
