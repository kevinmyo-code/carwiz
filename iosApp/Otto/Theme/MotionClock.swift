import SwiftUI

struct MotionClock<Face: View>: View {
    let restsAt: Date?
    @ViewBuilder let face: (Date) -> Face
    @Environment(\.loops) private var loops
    @State private var restedAt: Date?

    var body: some View {
        TimelineView(.animation(paused: !loops || rested)) { context in
            face(rested ? .distantFuture : context.date)
        }
        .task(id: restsAt) {
            guard let restsAt else { return }
            try? await Task.sleep(for: .seconds(max(0, restsAt.timeIntervalSinceNow)))
            if !Task.isCancelled {
                restedAt = restsAt
            }
        }
    }

    private var rested: Bool {
        restsAt != nil && restedAt == restsAt
    }
}
