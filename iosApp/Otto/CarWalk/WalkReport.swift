import SwiftUI

struct WalkReport: View {
    let shown: CarWalkShown
    let badPhotos: Car3dShown.Build?
    let trouble: String?
    let actions: CarWalkActions
    let onAsk: (CarWalkAsk) -> Void

    var body: some View {
        let gaps = shown.rings.filter { !$0.round }
        ScrollView {
            VStack(alignment: .leading, spacing: OttoSpace.apart) {
                if let trouble {
                    WalkTroubleBanner(trouble: trouble, onAppSettings: actions.onAppSettings)
                }
                if let badPhotos {
                    StatusBlock(tone: .plain, icon: nil, word: Car3dWords.title(badPhotos), line: Car3dWords.line(badPhotos))
                }
                StatusBlock(tone: .plain, icon: nil, word: gaps.isEmpty ? Words.walkAllDone : Words.walkMissing, line: Words.walkPhotos(shown.photos))
                if !gaps.isEmpty {
                    Block(spacing: 0) {
                        ForEach(gaps) { ring in
                            LogRow(ruled: ring.id != gaps.first?.id) {
                                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                                    OttoText(ring.name.title, .heading)
                                    Muted(text: WalkWords.missing(ring))
                                }
                                .frame(maxWidth: .infinity, alignment: .leading)
                            }
                        }
                    }
                }
                if badPhotos == nil || !gaps.isEmpty {
                    TextButton(text: Words.walkStartOver) { onAsk(.startOver) }
                }
            }
            .padding(.horizontal, OttoSpace.edge)
        }
        Foot {
            if !gaps.isEmpty {
                if badPhotos == nil {
                    TonalButton(text: Words.walkBuild, enabled: shown.enoughPhotos) { onAsk(.build) }
                }
                SolidButton(text: Words.walkFillGaps, action: actions.onStart)
            } else if badPhotos != nil {
                SolidButton(text: Words.walkStartOver) { onAsk(.startOver) }
            } else {
                SolidButton(text: Words.walkBuild) { onAsk(.build) }
            }
        }
    }
}
