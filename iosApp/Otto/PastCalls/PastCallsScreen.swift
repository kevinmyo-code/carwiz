import SwiftUI

struct PastCallsScreen: View {
    let calls: PastCallsShown.Calls
    let synced: Bool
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
                ScreenTitle(Words.pastCalls)
                ScrollView {
                    LoadedList(loading: loading) {
                        list
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if asking {
                ConfirmSheet(
                    title: Words.deleteAllCallsTitle,
                    message: Words.deleteAllCallsBody,
                    secondMessage: synced ? Words.deleteAllCallsOnAllPhones : nil,
                    action: Words.delete,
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

    private var loading: Bool {
        if case .loading = calls {
            return true
        }
        return false
    }

    @ViewBuilder
    private var list: some View {
        switch calls {
        case .loading:
            EmptyView()
        case .unreadable:
            Note(text: Words.pastCallsUnreadable, line: nil)
            deleteAllButton
        case let .kept(kept):
            if kept.isEmpty {
                Note(text: Words.pastCallsNone, line: Words.pastCallsNoneLine)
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
        TonalButton(text: Words.deleteAllCalls, wide: false) { asking = true }
    }
}
