import SwiftUI

struct BuildSection: View {
    let build: CarBuild

    var body: some View {
        Block(head: Words.buildCard, spacing: 0) {
            ForEach(BuildWords.lines(build)) { line in
                BuildRow(line: line)
            }
        }
    }
}

private struct BuildRow: View {
    let line: BuildLine

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            RowRule()
            ViewThatFits(in: .horizontal) {
                HStack(spacing: OttoSpace.row) {
                    label
                    Spacer(minLength: 0)
                    OttoText(line.value, .heading)
                }
                VStack(alignment: .leading, spacing: 0) {
                    label
                    OttoText(line.value, .heading)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(.vertical, OttoSpace.near)
            .frame(minHeight: OttoSize.touch)
            .accessibilityElement(children: .combine)
        }
    }

    private var label: some View {
        OttoText(line.label, .body, color: OttoColors.muted)
    }
}
