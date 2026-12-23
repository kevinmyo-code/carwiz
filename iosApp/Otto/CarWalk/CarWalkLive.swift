import SwiftUI

struct CarWalkLive<Picture: View>: View {
    let phase: CarWalkShown.CameraOn
    let shown: CarWalkShown
    let place: WalkPlace
    let actions: CarWalkActions
    @ViewBuilder let picture: Picture

    var body: some View {
        VStack(spacing: OttoSpace.apart) {
            say
            picture
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(OttoColors.sunk)
                .clipShape(RoundedRectangle(cornerRadius: OttoRadius.field))
            progress
        }
        .padding(OttoSpace.edge)
        .background(OttoColors.page.ignoresSafeArea())
        .sensoryFeedback(.selection, trigger: shown.photos) { before, now in now > before }
        .onChange(of: loud) { AccessibilityNotification.Announcement(loud).post() }
    }

    private var say: some View {
        Block(spacing: OttoSpace.tight) {
            OttoText(loud, .state)
                .fixedSize(horizontal: false, vertical: true)
            if case .inFront = phase {
                OttoText(Words.walkInFrontLine, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private var loud: String {
        switch phase {
        case .inFront: Words.walkInFront
        case let .walking(_, hint): WalkWords.hint(hint)
        case let .lapDone(done, _): Words.walkLapDone(done.lap)
        }
    }

    private var progress: some View {
        Block {
            if case .lapDone = phase {
                lap
            } else {
                HStack(spacing: OttoSpace.gutter) {
                    WalkRingMap(filled: shown.taken(on: phase.lap), slots: shown.slots, place: place)
                    VStack(alignment: .leading, spacing: OttoSpace.tight) {
                        lap
                        Muted(text: Words.walkPhotos(shown.photos))
                    }
                }
            }
            buttons
                .environment(\.footButtons, true)
        }
    }

    @ViewBuilder private var lap: some View {
        OttoText(Words.walkLap(phase.lap.lap), .subtitle)
        OttoText(phase.lap.hold, .body)
            .fixedSize(horizontal: false, vertical: true)
    }

    @ViewBuilder private var buttons: some View {
        switch phase {
        case .inFront: SolidButton(text: Words.walkInFrontReady, action: actions.onInFront)
        case let .lapDone(_, next): SolidButton(text: Words.walkStartLap(next.lap), action: actions.onStartLap)
        case .walking: EmptyView()
        }
        TonalButton(text: Words.walkFinish, action: actions.onFinish)
    }
}
