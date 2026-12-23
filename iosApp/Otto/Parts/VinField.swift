import OttoShared
import SwiftUI

struct VinField: View {
    let label: String
    @Binding var text: String
    var help: String = Words.vinHelp
    var wrong: String?
    var reader: PhotoReader = VisionPhotoReader()
    @State private var scan = VinScan.notStarted

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            Field(label: label, text: $text, capitals: .characters, keyboard: .asciiCapable, help: help, wrong: wrong, face: .code)
            CameraOnly {
                CameraButton(text: scan == .reading ? Words.vinScanning : Words.vinScan, enabled: scan != .reading, onShot: read, onRefused: { end(.cameraRefused) })
                OttoText(scan.line, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .onChange(of: text) { _, typed in
            if scan != .reading && scan != .found(typed) {
                scan = .notStarted
            }
        }
    }

    private func read(_ photo: PhotoPick) {
        scan = .reading
        Task { @MainActor in
            end(VinScan(await reader.read(photo)))
        }
    }

    private func end(_ ended: VinScan) {
        scan = ended
        if case let .found(vin) = ended {
            text = vin
        }
        AccessibilityNotification.Announcement(ended.line).post()
    }
}

private enum VinScan: Equatable {
    case notStarted
    case reading
    case found(String)
    case notFound
    case unreadable
    case cameraRefused

    init(_ photo: PhotoText) {
        switch photo {
        case let .lines(lines):
            self = PrintedText.shared.vin(lines: lines).map(VinScan.found) ?? .notFound
        case .unreadable:
            self = .unreadable
        }
    }

    var line: String {
        switch self {
        case .notStarted, .reading: return Words.vinScanHelp
        case .found: return Words.vinScanFound
        case .notFound: return Words.vinScanNotFound
        case .unreadable: return Words.callPhotoUnreadable
        case .cameraRefused: return Words.vinScanRefused
        }
    }
}
