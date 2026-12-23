import SwiftUI

struct CarScan: View {
    let in3d: Car3dShown?

    var body: some View {
        if let in3d {
            Car3dSweep(file: in3d.file, paint: in3d.paint)
                .id(in3d.file)
        } else {
            Block { ScanSweep() }
        }
    }
}

private struct Car3dSweep: View {
    let paint: CarPaint
    @StateObject private var stage: Car3dStage

    init(file: String, paint: CarPaint) {
        self.paint = paint
        _stage = StateObject(wrappedValue: Car3dStage(file: file))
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
                stage.paint(paint)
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
