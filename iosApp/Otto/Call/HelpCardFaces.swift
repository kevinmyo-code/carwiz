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
    let caption: String
    let spots: [ShownSpot]
    let sites: [String]

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(engine, .heading)
            SketchCanvas(sketch: sketch)
            OttoText(caption, .small, color: OttoColors.muted)
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(spots.enumerated()), id: \.offset) { index, spot in
                    NumberedRow(number: index + 1, title: spot.name, detail: spot.check, ruled: index > 0)
                }
            }
            OttoText(Words.cardLeakSources(sites.joined(separator: ", ")), .small, color: OttoColors.muted)
        }
    }
}

struct MisfireFace: View {
    let misfire: ShownMisfire

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(misfire.code, .code)
            OttoText(misfire.heading, .heading)
            SketchCanvas(sketch: misfire.sketch, said: misfire.sketchSaid)
            OttoText(misfire.caption, .small, color: OttoColors.muted)
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(misfire.steps.enumerated()), id: \.offset) { index, step in
                    NumberedRow(number: step.number, title: step.title, detail: step.detail, ruled: index > 0)
                }
            }
        }
    }
}

private struct NumberedRow: View {
    let number: Int?
    let title: String
    let detail: String
    let ruled: Bool

    var body: some View {
        LogRow(ruled: ruled) {
            if let number {
                NumberDisc(number: number)
            }
            VStack(alignment: .leading, spacing: 0) {
                OttoText(title, .strong)
                OttoText(detail, .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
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
