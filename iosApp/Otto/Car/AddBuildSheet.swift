import OttoShared
import SwiftUI

struct AddBuildSheet: View {
    let actions: BuildSheetActions
    let onDismiss: () -> Void
    var reader: PhotoReader = VisionPhotoReader()
    @State private var pasted = ""
    @State private var step = SheetStep.asking

    var body: some View {
        if case let .reviewing(sheet) = step {
            ReviewBuildSheet(
                sheet: sheet,
                anotherCar: actions.anotherCar(sheet),
                onEdit: { step = .reviewing($0) },
                onSave: { read in
                    actions.onSave(read)
                    onDismiss()
                },
                onDismiss: onDismiss
            )
        } else {
            giving
        }
    }

    private var giving: some View {
        Sheet(title: Words.sheetAdd, onDismiss: onDismiss) {
            PhotoPickButtons(take: Words.sheetPhoto, choose: Words.sheetGallery, onPick: read, onRefused: { end(.cameraRefused) })
                .disabled(step.isReading)
            if let line = step.line {
                OttoText(line, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Field(label: Words.sheetPaste, text: $pasted, capitals: .never, axis: .vertical)
                .lineLimit(AddBuildSheet.linesShown)
        } buttons: {
            TonalButton(text: Words.cancel, action: onDismiss)
            SolidButton(text: Words.sheetRead, enabled: !step.isReading && pasted.contains { !$0.isWhitespace }) {
                end(SheetStep.of([pasted]))
            }
        }
        .onChange(of: pasted) { _, _ in
            if !step.isReading {
                step = .asking
            }
        }
    }

    private func read(_ photo: PhotoPick) {
        step = .reading
        Task { @MainActor in
            switch await reader.read(photo) {
            case let .lines(lines): end(SheetStep.of(lines))
            case .unreadable: end(.unreadable)
            }
        }
    }

    private func end(_ ended: SheetStep) {
        step = ended
        if let line = ended.line {
            AccessibilityNotification.Announcement(line).post()
        }
    }

    private static let linesShown = 8
}

private enum SheetStep {
    case asking
    case reading
    case nothingFound
    case unreadable
    case cameraRefused
    case reviewing(ReadSheetView)

    static func of(_ lines: [String]) -> SheetStep {
        let sheet = PrintedText.shared.sheet(lines: lines)
        return sheet.options.isEmpty ? .nothingFound : .reviewing(sheet)
    }

    var isReading: Bool {
        if case .reading = self {
            return true
        }
        return false
    }

    var line: String? {
        switch self {
        case .asking, .reviewing: return nil
        case .reading: return Words.sheetReading
        case .nothingFound: return Words.sheetNone
        case .unreadable: return Words.callPhotoUnreadable
        case .cameraRefused: return Words.callPhotoCameraRefused
        }
    }
}
