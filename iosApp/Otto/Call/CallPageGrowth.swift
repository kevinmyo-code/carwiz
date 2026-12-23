import SwiftUI

struct CallStage {
    let room: CGRect
    let place: CallPlace?

    static let coordinates = "call"
}

private struct CallStageKey: EnvironmentKey {
    static let defaultValue: CallStage? = nil
}

private struct CallGrowthKey: EnvironmentKey {
    static let defaultValue = CallGrowth.open
}

extension EnvironmentValues {
    var callStage: CallStage? {
        get { self[CallStageKey.self] }
        set { self[CallStageKey.self] = newValue }
    }

    var callGrowth: CallGrowth {
        get { self[CallGrowthKey.self] }
        set { self[CallGrowthKey.self] = newValue }
    }
}

struct CallPageGrowth: ViewModifier, Animatable {
    var progress: Double
    let leaving: Bool
    @Environment(\.callStage) private var stage
    @Environment(\.callGrowth) private var around

    init(progress: Double, leaving: Bool) {
        self.progress = progress
        self.leaving = leaving
    }

    var animatableData: Double {
        get { progress }
        set { progress = newValue }
    }

    func body(content: Content) -> some View {
        content
            .environment(\.callGrowth, CallGrowth(progress: min(progress, around.progress), from: stage?.place))
            .clipShape(GrownBlock(growth: growth, room: stage?.room))
            .opacity(growth.cover)
            .allowsHitTesting(!leaving)
            .accessibilityHidden(leaving)
    }

    private var growth: CallGrowth {
        CallGrowth(progress: progress, from: stage?.place)
    }
}

private struct GrownBlock: Shape {
    let growth: CallGrowth
    let room: CGRect?

    func path(in rect: CGRect) -> Path {
        RoundedRectangle(cornerRadius: growth.corner).path(in: growth.block(in: room ?? rect))
    }
}

struct FadesWithCall: ViewModifier {
    @Environment(\.callGrowth) private var growth

    func body(content: Content) -> some View {
        content.opacity(growth.rest)
    }
}

struct CallPageMotion: ViewModifier {
    let grows: Bool
    let onOpened: () -> Void
    @Environment(\.moves) private var moves

    func body(content: Content) -> some View {
        content
            .modifier(Arrives(with: moves ? opening : nil, from: CallPageGrowth(progress: 0, leaving: false), to: CallPageGrowth(progress: 1, leaving: false), onArrived: onOpened))
            .transition(moves ? closing : .identity)
    }

    private var opening: Animation {
        grows ? .linear(duration: OttoMotion.callOpen) : OttoMotion.out(OttoMotion.arrive)
    }

    private var closing: AnyTransition {
        .asymmetric(
            insertion: .identity,
            removal: .modifier(active: CallPageGrowth(progress: 0, leaving: true), identity: CallPageGrowth(progress: 1, leaving: false))
                .animation(grows ? .linear(duration: OttoMotion.callClose) : OttoMotion.out(OttoMotion.leave))
        )
    }
}
