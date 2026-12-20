import SwiftUI

struct GuidedTestFace: View {
    let code: String
    let name: String
    let steps: [ShownStep]
    let result: [String]

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(code, .code)
            OttoText(name, .heading)
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                    LogRow(ruled: index > 0) {
                        SketchCanvas(sketch: step.sketch)
                            .frame(width: GuidedTestFace.pictogram, height: GuidedTestFace.pictogram)
                        VStack(alignment: .leading, spacing: 0) {
                            OttoText(step.title, .strong)
                            OttoText(step.detail, .small, color: OttoColors.muted)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        OttoText(step.done ? Words.cardStepDone : Words.cardStepToDo, .label, color: step.done ? OttoColors.muted : OttoColors.ink)
                    }
                }
            }
            ForEach(Array(result.enumerated()), id: \.offset) { _, line in
                OttoText(line, .body)
            }
        }
    }

    private static let pictogram: CGFloat = 48
}

struct LeakHuntFace: View {
    let engine: String
    let sketch: ShownSketch
    let spots: [ShownSpot]
    let sites: [String]

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(engine, .heading)
            SketchCanvas(sketch: sketch)
            OttoText(Words.cardLeakTopView, .small, color: OttoColors.muted)
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(spots.enumerated()), id: \.offset) { index, spot in
                    LogRow(ruled: index > 0) {
                        NumberDisc(number: index + 1)
                        VStack(alignment: .leading, spacing: 0) {
                            OttoText(spot.name, .strong)
                            OttoText(spot.check, .small, color: OttoColors.muted)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
            OttoText(Words.cardLeakSources(sites.joined(separator: ", ")), .small, color: OttoColors.muted)
        }
    }
}

private struct NumberDisc: View {
    let number: Int

    var body: some View {
        OttoText("\(number)", OttoType.code.sized(13, line: 16), color: OttoColors.card)
            .frame(width: NumberDisc.size, height: NumberDisc.size)
            .background(OttoColors.ink, in: Circle())
    }

    private static let size: CGFloat = 22
}
