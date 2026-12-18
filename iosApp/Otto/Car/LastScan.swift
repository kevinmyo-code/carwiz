import Foundation
import OttoShared

struct LastScan {
    struct Monitors {
        let complete: Int
        let supported: Int
        let lit: Int
        let rows: [MonitorRow]
    }

    struct MonitorRow: Identifiable {
        let monitor: String
        let ready: Bool

        var id: String { monitor }
    }

    let scanned: Date
    let activeCodes: Int
    let codesRead: Bool
    let monitors: Monitors?

    var codesCount: Int? {
        codesRead || activeCodes > 0 ? activeCodes : nil
    }

    static let monitorSegments = 7
}

extension LastScan {
    init(view: LastScanView) {
        scanned = Date(timeIntervalSince1970: view.scannedSeconds)
        activeCodes = Int(view.activeCodes)
        codesRead = view.codesRead
        monitors = view.monitors.map { monitors in
            Monitors(
                complete: Int(monitors.complete),
                supported: Int(monitors.supported),
                lit: Int(monitors.lit(ticks: Int32(LastScan.monitorSegments))),
                rows: monitors.rows.map { MonitorRow(monitor: $0.monitor, ready: $0.ready) }
            )
        }
    }
}
