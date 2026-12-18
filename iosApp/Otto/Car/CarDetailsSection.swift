import SwiftUI

struct CarDetailsSection: View {
    let about: AboutCar
    let photo: CarPhoto?
    let onPhoto: (PhotoPick) -> Void
    let onRemovePhoto: () -> Void
    let onRename: () -> Void

    var body: some View {
        Block(head: AboutCarWords.title, note: decoded == nil ? nil : AboutCarWords.notAsked) {
            CarPhotoControls(photo: photo, onPick: onPhoto, onRemove: onRemovePhoto)
            lookup
            if let reading = about.odometer {
                FoundRow(label: AboutCarWords.odometerLabel, value: AboutCarWords.odometer(reading), source: AboutCarWords.read(reading), ruled: !found.isEmpty)
            }
            TextButton(text: AboutCarWords.rename, action: onRename)
                .padding(.leading, -OttoSpace.row)
        }
    }

    private var decoded: AboutCar.Decoded? {
        if case let .decoded(decoded) = about.lookup {
            return decoded
        }
        return nil
    }

    private var found: [FoundDetail] {
        decoded.map(AboutCarWords.found) ?? []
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
            ForEach(Array(found.enumerated()), id: \.element.id) { index, row in
                FoundRow(label: row.label, value: row.value, source: AboutCarWords.fromVin, ruled: index > 0)
            }
        }
    }
}

private struct FoundRow: View {
    let label: String
    let value: String
    let source: String
    let ruled: Bool

    var body: some View {
        VStack(spacing: 0) {
            if ruled {
                RowRule()
            }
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
