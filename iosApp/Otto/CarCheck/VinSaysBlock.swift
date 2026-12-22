import SwiftUI

struct VinSaysBlock: View {
    let vin: CheckShown.VinSays
    let buying: Bool

    var body: some View {
        Block(head: Words.checkVinSays, spacing: 0) {
            FactRow(name: Words.detailVin, value: vin.vin, face: .code)
            if let decoded = vin.decoded {
                ForEach(CheckWords.vinLines(decoded)) { line in
                    FactRow(name: line.label, value: line.value)
                }
                ForEach(decoded.warnings, id: \.self) { warning in
                    Quiet(text: AboutCarWords.warning(warning))
                }
                if buying {
                    Quiet(text: Words.checkAdSame)
                }
            }
        }
    }
}

struct DifferingVinsBlock: View {
    let vins: CheckShown.DifferingVins
    let buying: Bool
    let onFix: () -> Void

    var body: some View {
        Block(spacing: OttoSpace.row) {
            WholeVin(whose: Words.checkYouTyped, vin: vins.typed)
            WholeVin(whose: Words.checkCarSays, vin: vins.fromCar)
            OttoText(buying ? Words.checkCompareBuying : Words.checkCompareHelping, .body)
                .fixedSize(horizontal: false, vertical: true)
            if vins.canFix {
                SolidButton(text: Words.checkFixVin, action: onFix)
            }
        }
    }
}

private struct WholeVin: View {
    let whose: String
    let vin: String

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            OttoText(whose, .label, color: OttoColors.muted)
            OttoText(vin, .code)
                .fixedSize(horizontal: false, vertical: true)
                .padding(OttoSpace.gutter)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(OttoColors.sunk, in: RoundedRectangle(cornerRadius: OttoRadius.field))
        }
        .accessibilityElement(children: .combine)
    }
}
