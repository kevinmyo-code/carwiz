import SwiftUI

struct CallClock<Face: View>: View {
    let fixed: String?
    let startedAt: Date?
    @ViewBuilder let face: (String?) -> Face

    var body: some View {
        if fixed == nil, let startedAt {
            TimelineView(.periodic(from: startedAt, by: 1)) { context in
                face(clockText(context.date.timeIntervalSince(startedAt)))
            }
        } else {
            face(fixed)
        }
    }

    private func clockText(_ seconds: TimeInterval) -> String {
        let whole = max(0, Int(seconds))
        return String(format: "%d:%02d", whole / 60, whole % 60)
    }
}
