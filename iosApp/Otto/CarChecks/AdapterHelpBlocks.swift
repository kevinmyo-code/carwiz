import OttoShared
import SwiftUI

struct PortBlock: View {
    let port: PortSpot

    var body: some View {
        Block(head: Words.portHead) {
            Plain(text: port.words)
        }
    }
}

struct AdapterPicksBlock: View {
    private let picks = AdapterPicks.shared.proposed

    var body: some View {
        Block(head: Words.adaptersThatWork, spacing: 0) {
            ForEach(Array(picks.enumerated()), id: \.offset) { index, pick in
                AdapterPickRow(pick: pick, ruled: index > 0)
            }
            RowRule()
            Muted(text: Words.adaptersNote(AdapterPicks.shared.PRICES_READ))
                .padding(.top, OttoSpace.row)
        }
    }
}

private struct AdapterPickRow: View {
    let pick: AdapterPick
    let ruled: Bool
    @Environment(\.openURL) private var openURL

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if ruled {
                RowRule()
            }
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(pick.name, .heading)
                    .fixedSize(horizontal: false, vertical: true)
                Muted(text: Words.adaptersPrice(pick.dollars, pick.note))
            }
            .padding(.top, OttoSpace.row)
            TextButton(text: Words.cardViewOnAmazon) {
                guard let listing = URL(string: pick.listing) else { return }
                openURL(listing)
            }
            .padding(.leading, -OttoSpace.row)
            .padding(.bottom, OttoSpace.near)
        }
    }
}
