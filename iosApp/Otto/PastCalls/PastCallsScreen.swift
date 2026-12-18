import SwiftUI

struct PastCallsScreen: View {
    let calls: PastCallsShown.Calls
    let onOpen: (PastCallsShown.Call) -> Void
    let onDeleteAll: () -> Void
    let onBack: () -> Void

    @State private var asking = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle("Past calls")
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        list
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if asking {
                ConfirmSheet(
                    title: "Delete all calls?",
                    message: "Otto deletes every call transcript from this phone and any copy sent to Otto's server, and forgets everything Otto learned from your calls.",
                    action: "Delete",
                    onConfirm: {
                        asking = false
                        onDeleteAll()
                    },
                    onDismiss: { asking = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder
    private var list: some View {
        switch calls {
        case .loading:
            EmptyView()
        case .unreadable:
            Note(text: "Otto could not read your past calls.", line: nil)
            deleteAllButton
        case let .kept(kept):
            if kept.isEmpty {
                Note(text: "No calls yet.", line: "Call Otto and the call lands here.")
            } else {
                Block(spacing: 0) {
                    ForEach(Array(kept.enumerated()), id: \.element.id) { index, call in
                        PastCallRow(call: call, ruled: index > 0) { onOpen(call) }
                    }
                }
                deleteAllButton
            }
        }
    }

    private var deleteAllButton: some View {
        TonalButton(text: "Delete all calls", wide: false) { asking = true }
    }
}
