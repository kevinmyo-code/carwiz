import SwiftUI

struct MemoryScreen: View {
    let shown: MemoryShown
    let synced: Bool
    let onForget: (MemoryShown.Row) -> Void
    let onForgetEverything: () -> Void
    let onUndo: (MemoryShown.Undo) -> Void
    let onUndoGone: (MemoryShown.Undo) -> Void
    let onBack: () -> Void

    @State private var asking = false

    private static let notChanged = Words.memoryNotChanged

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(Words.memoryOpen)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        if !shown.remembers {
                            Note(text: Words.memoryOff, line: Words.memoryOffLine)
                        }
                        if shown.failed {
                            OttoText(MemoryScreen.notChanged, .strong)
                                .fixedSize(horizontal: false, vertical: true)
                                .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                                .padding(.vertical, OttoSpace.row)
                                .onAppear { AccessibilityNotification.Announcement(MemoryScreen.notChanged).post() }
                        }
                        LoadedList(loading: loading) {
                            shelf
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if let undo = shown.undo {
                UndoToast(text: Words.memoryForgotten, action: Words.undo, key: undo.id, shownFor: undo.shownFor, onUndo: { onUndo(undo) }, onGone: { onUndoGone(undo) })
            }
            if asking {
                ConfirmSheet(
                    title: Words.forgetEverythingTitle,
                    message: Words.forgetEverythingBody,
                    secondMessage: synced ? Words.deleteOnAllPhones : nil,
                    action: Words.forget,
                    onConfirm: {
                        asking = false
                        onForgetEverything()
                    },
                    onDismiss: { asking = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var loading: Bool {
        if case .loading = shown.shelf {
            return true
        }
        return false
    }

    @ViewBuilder
    private var shelf: some View {
        switch shown.shelf {
        case .loading:
            EmptyView()
        case .unreadable:
            Note(text: Words.memoryUnreadable, line: nil)
            forgetEverythingButton
        case let .kept(kept):
            if kept.empty {
                Note(text: Words.memoryNone, line: Words.memoryNoneLine)
            } else {
                keptList(kept)
                forgetEverythingButton
            }
        }
    }

    @ViewBuilder
    private func keptList(_ kept: MemoryShown.Kept) -> some View {
        if !kept.profile.isEmpty {
            group(Words.memoryProfile, kept.profile)
        }
        if !kept.aboutYou.isEmpty {
            group(Words.memoryAboutYou, kept.aboutYou)
        }
        ForEach(kept.cars) { car in
            group(car.name ?? Words.memoryOtherCar, car.rows)
        }
        if !kept.notes.isEmpty {
            group(Words.memoryCallNotes, kept.notes)
        }
        if !kept.unread.isEmpty {
            Block(head: Words.memoryNotTaken) {
                ForEach(kept.unread) { unread in
                    OttoText(unread.words, .lead)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
    }

    private func group(_ head: String, _ rows: [MemoryShown.Row]) -> some View {
        Block(head: head, spacing: 0) {
            ForEach(Array(rows.enumerated()), id: \.element.id) { index, row in
                MemoryRow(row: row, ruled: index > 0, onForget: { onForget(row) })
            }
        }
    }

    private var forgetEverythingButton: some View {
        TextButton(text: Words.forgetEverything) { asking = true }
    }
}
