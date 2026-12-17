import SwiftUI

struct CarDetailsSection: View {
    let about: AboutCar
    let onRename: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Rectangle().fill(OttoColors.ruleStrong).frame(height: OttoStroke.rule)
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                HStack {
                    OttoText(AboutCarWords.title, .label, color: OttoColors.muted)
                        .accessibilityAddTraits(.isHeader)
                    Spacer()
                    if case .decoded = about.lookup {
                        OttoText(AboutCarWords.notAsked, .label, color: OttoColors.muted)
                    }
                }
                lookup
                if let reading = about.odometer {
                    FoundRow(label: AboutCarWords.odometerLabel, value: AboutCarWords.odometer(reading), source: AboutCarWords.read(reading))
                }
                QuietButton(text: AboutCarWords.rename, action: onRename)
            }
            .padding(.top, OttoSpace.row)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder private var lookup: some View {
        switch about.lookup {
        case .needsVin:
            Muted(text: AboutCarWords.needsVin)
        case .pending:
            Muted(text: AboutCarWords.pending)
        case .unreachable:
            Plain(text: AboutCarWords.unreachable)
        case .badAnswer:
            Plain(text: AboutCarWords.badAnswer)
        case .unknownVin:
            Plain(text: AboutCarWords.unknownVin)
        case let .decoded(decoded):
            ForEach(decoded.warnings, id: \.self) { warning in
                Banner(title: AboutCarWords.warning(warning), line: nil) { EmptyView() }
            }
            ForEach(AboutCarWords.found(decoded)) { row in
                FoundRow(label: row.label, value: row.value, source: AboutCarWords.fromVin)
            }
        }
    }
}

private struct FoundRow: View {
    let label: String
    let value: String
    let source: String

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            HStack(spacing: OttoSpace.row) {
                Punched(icon: .check)
                    .foregroundStyle(OttoColors.ink)
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(label, .label, color: OttoColors.muted)
                    OttoText(value, .heading)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                OttoText(source, .small, color: OttoColors.muted)
            }
            .frame(minHeight: OttoSize.foundRow)
            .accessibilityElement(children: .combine)
        }
    }
}

private struct Muted: View {
    let text: String

    var body: some View {
        OttoText(text, .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
    }
}

private struct Plain: View {
    let text: String

    var body: some View {
        OttoText(text, .body)
            .fixedSize(horizontal: false, vertical: true)
    }
}
