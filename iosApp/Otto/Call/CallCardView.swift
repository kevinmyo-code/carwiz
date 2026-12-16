import SwiftUI

struct CallCardView: View {
    let card: ShownCard
    var minHeight: CGFloat = 0

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(spacing: OttoSpace.near) {
                OttoText(head, .label, color: OttoColors.muted)
                Spacer(minLength: 0)
                OttoText(source, .small, color: OttoColors.muted)
            }
            switch card {
            case let .code(code, meaning): CodeFace(code: code, meaning: meaning)
            case let .gauge(name, reading): GaugeFace(name: name, reading: reading)
            }
        }
        .padding(OttoSpace.row)
        .frame(maxWidth: .infinity, minHeight: minHeight, alignment: .topLeading)
        .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
    }

    private var head: String {
        switch card {
        case .code: "Trouble code"
        case .gauge: "Live"
        }
    }

    private var source: String {
        switch card {
        case .code, .gauge(_, .ended): "From the car"
        case .gauge: "From the car, each second"
        }
    }
}

private struct CodeFace: View {
    let code: String
    let meaning: String

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(spacing: OttoSpace.near) {
                Punched(icon: .engine, size: CodeFace.glyph)
                    .foregroundStyle(OttoColors.fault)
                OttoText(code.uppercased(), OttoType.code.sized(28, line: 32))
            }
            OttoText(meaning, .heading)
        }
    }

    private static let glyph: CGFloat = 28
}

private struct GaugeFace: View {
    let name: String
    let reading: ShownGauge

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(alignment: .bottom, spacing: OttoSpace.near) {
                OttoText(name, .label, color: OttoColors.muted)
                    .frame(maxWidth: .infinity, alignment: .leading)
                switch reading {
                case .notRead: OttoText("Not read", .heading, color: OttoColors.muted)
                case .ended: OttoText("Call ended", .heading, color: OttoColors.muted)
                case let .read(value, unit, _, _, _):
                    HStack(alignment: .bottom, spacing: OttoSpace.tight) {
                        OttoText(value, .figure)
                        OttoText(unit, OttoType.figure.sized(20, line: 24), color: OttoColors.muted)
                    }
                }
            }
            if case let .read(_, unit, low, high, lit) = reading {
                GaugeTicks(lit: lit)
                HStack {
                    OttoText("Low \(low) \(unit)", .small, color: OttoColors.muted)
                    Spacer(minLength: OttoSpace.near)
                    OttoText("High \(high) \(unit)", .small, color: OttoColors.muted)
                }
            }
        }
    }
}

private struct GaugeTicks: View {
    let lit: Int

    var body: some View {
        HStack(spacing: GaugeTicks.gap) {
            ForEach(0..<ShownGauge.ticks, id: \.self) { tick in
                if tick < lit {
                    Tick().fill(OttoColors.ink)
                } else {
                    Tick().fill(OttoColors.tickOff)
                        .overlay(Tick().stroke(OttoColors.tickOffEdge, lineWidth: OttoStroke.rule * 2).clipShape(Tick()))
                }
            }
        }
        .padding(.horizontal, GaugeTicks.side)
        .frame(height: GaugeTicks.height)
        .accessibilityHidden(true)
    }

    private static let height: CGFloat = 8
    private static let gap: CGFloat = 3
    private static let side: CGFloat = 2
}
