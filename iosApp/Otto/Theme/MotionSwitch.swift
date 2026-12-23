import SwiftUI

private struct MovesKey: EnvironmentKey {
    static let defaultValue = false
}

private struct LoopsKey: EnvironmentKey {
    static let defaultValue = false
}

extension EnvironmentValues {
    var moves: Bool {
        get { self[MovesKey.self] }
        set { self[MovesKey.self] = newValue }
    }

    var loops: Bool {
        get { self[LoopsKey.self] }
        set { self[LoopsKey.self] = newValue }
    }
}

struct MotionSwitch: ViewModifier {
    let fixed: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase

    func body(content: Content) -> some View {
        content
            .environment(\.moves, moves)
            .environment(\.loops, moves && scenePhase == .active)
    }

    private var moves: Bool {
        !fixed && !reduceMotion
    }
}
