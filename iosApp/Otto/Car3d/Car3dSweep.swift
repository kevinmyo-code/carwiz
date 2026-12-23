import SwiftUI

struct CarScan: View {
    let files: Car3dFiles?

    var body: some View {
        if let files {
            Car3dSweep(files: files)
                .id(files)
        } else {
            Block { ScanSweep() }
        }
    }
}

private struct Car3dSweep: View {
    @StateObject private var stage: Car3dStage

    init(files: Car3dFiles) {
        _stage = StateObject(wrappedValue: Car3dStage(files: files))
    }

    var body: some View {
        let ready = stage.phase == .ready
        ZStack {
            if !failed {
                Car3dPicture(stage: stage)
                    .frame(height: Car3dSweep.height)
                    .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
                    .opacity(ready ? 1 : 0)
                    .allowsHitTesting(false)
            }
            if !ready {
                Block { ScanSweep() }
            }
        }
        .accessibilityHidden(true)
        .onChange(of: stage.phase) {
            if stage.phase == .ready {
                stage.sweep()
            }
        }
    }

    private var failed: Bool {
        guard case .failed = stage.phase else { return false }
        return true
    }

    private static let height: CGFloat = 200
}
