import SwiftUI

struct CarGauges: View {
    let scan: LastScan
    var now = Date()

    var body: some View {
        HStack(alignment: .top, spacing: 0) {
            CarGauge(label: "Codes") {
                if scan.codesRead || scan.activeCodes > 0 {
                    Figure(text: String(scan.activeCodes), color: scan.activeCodes > 0 ? OttoColors.fault : OttoColors.ink)
                } else {
                    NotRead()
                }
            }
            Rule()
            CarGauge(label: "Monitors") {
                if let monitors = scan.monitors {
                    Figure(text: "\(monitors.complete)/\(monitors.supported)", color: OttoColors.ink)
                        .accessibilityLabel("\(monitors.complete) of \(monitors.supported) ready")
                    TickBar(count: LastScan.monitorTicks, lit: monitors.lit, end: CarGauges.ticksEnd)
                        .frame(height: CarGauges.tickSlot)
                } else {
                    NotRead()
                }
            }
            Rule()
            CarGauge(label: "Last scan") {
                let age = ScanAge(from: scan.scanned, to: now)
                Figure(text: String(age.count), color: OttoColors.ink)
                OttoText(age.words, .small, color: OttoColors.muted)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    private static let tickSlot: CGFloat = 20
    private static let ticksEnd: CGFloat = 12
}

struct ScanAge {
    let count: Int
    let words: String

    init(from scanned: Date, to now: Date) {
        let minutes = max(0, Int(now.timeIntervalSince(scanned) / 60))
        if minutes < 60 {
            self.init(count: minutes, one: "minute ago", other: "minutes ago")
        } else if minutes < 24 * 60 {
            self.init(count: minutes / 60, one: "hour ago", other: "hours ago")
        } else {
            self.init(count: minutes / (24 * 60), one: "day ago", other: "days ago")
        }
    }

    private init(count: Int, one: String, other: String) {
        self.count = count
        words = count == 1 ? one : other
    }
}

private struct CarGauge<Value: View>: View {
    let label: String
    @ViewBuilder let value: Value

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            OttoText(label, .label, color: OttoColors.muted)
            value
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}

private struct Rule: View {
    var body: some View {
        Rectangle().fill(OttoColors.ruleStrong).frame(width: OttoStroke.rule)
            .padding(.trailing, OttoSpace.row)
    }
}

private struct Figure: View {
    let text: String
    let color: Color

    var body: some View {
        OttoText(text, .figure, color: color)
            .lineLimit(1)
    }
}

private struct NotRead: View {
    var body: some View {
        OttoText("Not read", .small, color: OttoColors.muted)
    }
}
