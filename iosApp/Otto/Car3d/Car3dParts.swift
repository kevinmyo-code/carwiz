import SwiftUI

struct Car3dParts: View {
    let files: Car3dFiles
    let due: [String]
    let history: (String) -> SpotHistory?
    @State private var tries = 0

    var body: some View {
        StagedParts(files: files, due: due, history: history, onRetry: { tries += 1 })
            .id(tries)
    }
}

private struct StagedParts: View {
    let due: [String]
    let history: (String) -> SpotHistory?
    let onRetry: () -> Void
    @StateObject private var stage: Car3dStage

    init(files: Car3dFiles, due: [String], history: @escaping (String) -> SpotHistory?, onRetry: @escaping () -> Void) {
        self.due = due
        self.history = history
        self.onRetry = onRetry
        _stage = StateObject(wrappedValue: Car3dStage(files: files))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.apart) {
            if case let .failed(why) = stage.phase {
                Note(text: Words.car3dFailed, line: why ?? Words.car3dViewerStopped)
                TonalButton(text: Words.tryAgain, wide: false, action: onRetry)
                    .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                Spacer(minLength: 0)
            } else {
                picture
                sides
                SpotBlock(spot: stage.tapped, history: stage.tapped.flatMap(history))
                    .frame(maxHeight: StagedParts.partHeight)
            }
        }
        .padding(.horizontal, OttoSpace.edge)
        .padding(.bottom, OttoSpace.row)
        .onChange(of: stage.phase) { markDue() }
        .onChange(of: due) { markDue() }
    }

    private var picture: some View {
        Car3dPicture(stage: stage)
            .overlay {
                if stage.phase == .loading {
                    OttoText(Words.car3dLoading, .body, color: OttoColors.muted)
                }
            }
            .environment(\.colorScheme, .light)
            .padding(.horizontal, -OttoSpace.edge)
    }

    private var sides: some View {
        HStack(spacing: OttoSpace.near) {
            ForEach(Car3dStage.Side.allCases, id: \.self) { side in
                Button { stage.look(side) } label: {
                    OttoText(Car3dWords.side(side), .button)
                        .oneLine()
                        .padding(.horizontal, OttoSpace.tight)
                        .frame(maxWidth: .infinity, minHeight: OttoSize.button)
                        .background(OttoColors.card, in: Capsule())
                        .contentShape(Capsule())
                }
                .buttonStyle(.plain)
            }
        }
    }

    private func markDue() {
        if stage.phase == .ready {
            stage.markDue(due)
        }
    }

    private static let partHeight: CGFloat = 220
}

private struct SpotBlock: View {
    let spot: String?
    let history: SpotHistory?

    var body: some View {
        ScrollView {
            Block(spacing: 0) {
                if let spot, let history {
                    OttoText(Car3dWords.spot(spot), .subtitle)
                        .accessibilityAddTraits(.isHeader)
                    rows(history)
                } else {
                    OttoText(Words.car3dHint, .body)
                }
            }
        }
        .id(spot)
    }

    @ViewBuilder private func rows(_ history: SpotHistory) -> some View {
        let known = history.due.count
        let listed = known + history.noRecord.count
        ForEach(Array(history.due.enumerated()), id: \.element.id) { index, due in
            DueRow(due: due, ruled: index > 0)
        }
        ForEach(Array(history.noRecord.enumerated()), id: \.element) { index, item in
            DueRow(noRecord: item, ruled: known + index > 0)
        }
        ForEach(Array(history.done.enumerated()), id: \.element.id) { index, entry in
            LogRow(ruled: listed + index > 0) {
                LogLine(entry: entry)
            }
        }
        if listed + history.done.count == 0 {
            Muted(text: MaintenanceWords.noRecord)
        }
    }
}
