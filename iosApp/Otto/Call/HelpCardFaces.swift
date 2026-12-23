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
            TestStepRows(steps: steps)
            ForEach(Array(result.enumerated()), id: \.offset) { _, line in
                OttoText(line, .body)
            }
        }
    }
}

struct TestStepRows: View {
    let steps: [ShownStep]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                LogRow(ruled: index > 0) {
                    SketchCanvas(sketch: step.sketch)
                        .frame(width: TestStepRows.pictogram, height: TestStepRows.pictogram)
                    VStack(alignment: .leading, spacing: 0) {
                        OttoText(step.title, .strong)
                        OttoText(step.detail, .small, color: OttoColors.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    OttoText(step.done ? Words.cardStepDone : Words.cardStepToDo, .label, color: step.done ? OttoColors.muted : OttoColors.ink)
                }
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
            MisfireLayout(misfire: misfire)
        }
    }
}

struct MisfireLayout: View {
    let misfire: ShownMisfire

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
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
