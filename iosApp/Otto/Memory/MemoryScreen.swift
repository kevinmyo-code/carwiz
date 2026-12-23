import SwiftUI

struct MemoryScreen: View {
    let shown: MemoryShown
    let cars: [RememberedCar]
    let synced: Bool
    let savedShownFor: Double
    let actions: MemoryActions
    let onBack: () -> Void
    var startsAsking: Asking?
    @State private var asking: Asking?
    @State private var saves: Int64 = 0
    @State private var savedShown: Int64?

    enum Asking {
        case aboutYou(AboutYou)
        case remember
        case forgetEverything
    }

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
            toast
            if let asking {
                sheet(asking)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear { asking = startsAsking }
    }

    @ViewBuilder
    private var toast: some View {
        if let savedShown {
            Toast(text: Words.aboutYouSaved, key: savedShown, shownFor: savedShownFor) { self.savedShown = nil }
        } else if let undo = shown.undo {
            UndoToast(text: Words.memoryForgotten, action: Words.undo, key: undo.id, shownFor: undo.shownFor, onUndo: { actions.onUndo(undo) }, onGone: { actions.onUndoGone(undo) })
        }
    }

    @ViewBuilder
    private func sheet(_ asking: Asking) -> some View {
        switch asking {
        case .aboutYou(.name):
            NameSheet(
                name: shown.name,
                reads: actions.readsName,
                onSave: { name in
                    actions.saveName(name)
                    saved()
                },
                onDismiss: dismiss
            )
        case let .aboutYou(.answer(slot)):
            if let answer = shown.answer(slot) {
                ProfileSheet(
                    answer: answer,
                    actions: actions,
                    onSaved: saved,
                    onRemove: {
                        dismiss()
                        forget { actions.onForgetAnswer(answer) }
                    },
                    onDismiss: dismiss
                )
            }
        case .remember:
            RememberSheet(cars: cars, learn: actions.learn, onSaved: saved, onDismiss: dismiss)
        case .forgetEverything:
            ConfirmSheet(
                title: Words.forgetEverythingTitle,
                message: Words.forgetEverythingBody,
                secondMessage: synced ? Words.deleteOnAllPhones : nil,
                action: Words.forget,
                onConfirm: {
                    dismiss()
                    actions.onForgetEverything()
                },
                onDismiss: dismiss
            )
        }
    }

    private func dismiss() {
        asking = nil
    }

    private func saved() {
        dismiss()
        if let undo = shown.undo {
            actions.onUndoGone(undo)
        }
        saves += 1
        savedShown = saves
    }

    private func forget(_ forgotten: () -> Void) {
        savedShown = nil
        forgotten()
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
            keptList(kept)
        }
    }

    @ViewBuilder
    private func keptList(_ kept: MemoryShown.Kept) -> some View {
        AboutYouBlock(
            name: shown.name,
            answers: kept.answers,
            learned: kept.aboutYou,
            onOpen: { asking = .aboutYou($0) },
            onForget: { row in forget { actions.onForget(row) } }
        )
        TonalButton(text: Words.rememberAdd) { asking = .remember }
        if kept.empty {
            Note(text: Words.memoryNone, line: Words.memoryNoneLine)
        } else {
            learnedOnCalls(kept)
            forgetEverythingButton
        }
    }

    @ViewBuilder
    private func learnedOnCalls(_ kept: MemoryShown.Kept) -> some View {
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
                MemoryRow(row: row, ruled: index > 0, onForget: { forget { actions.onForget(row) } })
            }
        }
    }

    private var forgetEverythingButton: some View {
        TextButton(text: Words.forgetEverything) { asking = .forgetEverything }
    }
}
