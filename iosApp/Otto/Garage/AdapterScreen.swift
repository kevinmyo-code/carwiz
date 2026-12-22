import SwiftUI

struct AdapterScreen: View {
    let shown: GarageShown
    let port: PortSpot
    let actions: ScanActions
    let onForget: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(GarageWords.adapterTitle)
            ScrollView {
                VStack(spacing: OttoSpace.apart) {
                    Block(head: GarageWords.adapterThisPhone) {
                        if let link = shown.link {
                            HeldLink(link: link, held: shown.held, release: GarageWords.adapterForget, onRelease: onForget)
                        } else {
                            OttoText(GarageWords.adapterNone, .small, color: OttoColors.muted)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                    Block(head: GarageWords.adapterFindTitle) {
                        find
                    }
                    PortBlock(port: port)
                    AdapterPicksBlock()
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder
    private var find: some View {
        switch shown.scan {
        case .idle:
            SolidButton(text: GarageWords.adapterFind, wide: false, action: actions.onStart)
        case let .searching(adapters):
            ScanSearching(adapters: adapters, actions: actions, pickWord: GarageWords.adapterUse, inUse: shown.heldKey)
        case let .seen(adapters):
            ScanSeen(adapters: adapters, actions: actions, pickWord: GarageWords.adapterUse, inUse: shown.heldKey)
        case let .reading(adapter):
            ScanReading(adapter: adapter)
        case let .failed(problem):
            ScanFailed(problem: problem, actions: actions)
        }
    }
}
