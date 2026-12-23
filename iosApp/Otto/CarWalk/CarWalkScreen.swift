import SwiftUI

struct CarWalkActions {
    let onStart: () -> Void
    let onInFront: () -> Void
    let onStartLap: () -> Void
    let onFinish: () -> Void
    let onBuild: () -> Void
    let onStartOver: () -> Void
    let onAppSettings: () -> Void
    let onBack: () -> Void

    static let ignored = CarWalkActions(onStart: {}, onInFront: {}, onStartLap: {}, onFinish: {}, onBuild: {}, onStartOver: {}, onAppSettings: {}, onBack: {})
}

enum CarWalkAsk {
    case build
    case startOver
}

struct CarWalkScreen<Picture: View>: View {
    let car: String
    let shown: CarWalkShown
    var badPhotos: Car3dShown.Build?
    let place: WalkPlace
    let actions: CarWalkActions
    var startsAsking: CarWalkAsk?
    @ViewBuilder let picture: Picture
    @State private var asking: CarWalkAsk?

    var body: some View {
        if case let .cameraOn(phase) = shown.phase {
            CarWalkLive(phase: phase, shown: shown, place: place, actions: actions) { picture }
        } else {
            ZStack(alignment: .bottom) {
                VStack(spacing: 0) {
                    TopBar(onBack: actions.onBack) {
                        Spacer(minLength: 0)
                    }
                    ScreenTitle(Words.walkTitle, line: car)
                    atRest
                }
                .frame(maxHeight: .infinity, alignment: .top)
                sheet
            }
            .background(OttoColors.page.ignoresSafeArea())
            .onAppear { asking = startsAsking }
        }
    }

    @ViewBuilder private var atRest: some View {
        switch shown.phase {
        case .loading, .cameraOn:
            EmptyView()
        case .unreadable:
            VStack(alignment: .leading, spacing: 0) {
                Note(text: Words.walkNotRead, line: nil)
                TonalButton(text: Words.walkStartOver, wide: false, action: actions.onStartOver)
                    .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, OttoSpace.edge)
        case let .resting(trouble):
            if shown.photos == 0 {
                WalkIntro(trouble: trouble, actions: actions)
            } else {
                WalkReport(shown: shown, badPhotos: badPhotos, trouble: trouble, actions: actions, onAsk: { asking = $0 })
            }
        }
    }

    @ViewBuilder private var sheet: some View {
        switch asking {
        case .build:
            ConfirmSheet(title: Words.walkBuildTitle, message: Words.walkBuildBody, action: Words.walkBuildConfirm, onConfirm: { close(actions.onBuild) }, onDismiss: { asking = nil })
        case .startOver:
            ConfirmSheet(title: Words.walkStartOverTitle, message: Words.walkStartOverBody, action: Words.delete, onConfirm: { close(actions.onStartOver) }, onDismiss: { asking = nil })
        case nil:
            EmptyView()
        }
    }

    private func close(_ action: () -> Void) {
        asking = nil
        action()
    }
}

struct WalkTroubleBanner: View {
    let trouble: String
    let onAppSettings: () -> Void

    var body: some View {
        Banner(title: WalkWords.trouble(trouble), line: nil) {
            if trouble == WalkWords.cameraRefused {
                TonalButton(text: Words.appSettings, wide: false, action: onAppSettings)
            }
        }
    }
}

private struct WalkIntro: View {
    let trouble: String?
    let actions: CarWalkActions

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: OttoSpace.apart) {
                if let trouble {
                    WalkTroubleBanner(trouble: trouble, onAppSettings: actions.onAppSettings)
                }
                Block(spacing: OttoSpace.row) {
                    OttoText(Words.walkIntroWhat, .lead)
                    ForEach([Words.walkIntroLight, Words.walkIntroRoom, Words.walkIntroFrame, Words.walkIntroLaps], id: \.self) { line in
                        OttoText(line, .body)
                    }
                    OttoText(Words.walkIntroStart, .strong)
                }
            }
            .padding(.horizontal, OttoSpace.edge)
        }
        Foot {
            SolidButton(text: Words.walkStart, action: actions.onStart)
        }
    }
}
