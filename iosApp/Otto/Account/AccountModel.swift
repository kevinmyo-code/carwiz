import Combine
import OttoShared

final class AccountModel: ObservableObject {
    @Published private(set) var shown = AccountShown()
    @Published private(set) var toast: AccountToast?

    private let account: PhoneAccount
    private var watch: CallWatch?
    private var toasts: Int64 = 0

    init(phone: OttoPhone) {
        account = phone.account
        watch = account.watch { [weak self] state, sync in
            self?.shown.holder = AccountShown.holder(state, sync: sync)
        }
    }

    deinit {
        watch?.stop()
    }

    var actions: AccountActions {
        AccountActions(onSignIn: signIn, onAddToAccount: account.addToThisAccount, onSignOut: signOut, onAskDelete: askDelete, onDelete: delete, onCloseDelete: closeDelete)
    }

    func refresh() {
        account.refresh()
    }

    func signIn(_ provider: SignInProvider) {
        guard shown.signingIn == nil, shown.holder == .signedOut else { return }
        shown.signingIn = provider
        account.signIn(provider: provider) { [weak self] end in
            guard let self else { return }
            self.shown.signingIn = nil
            if let failure = AccountWords.failure(end, with: provider) {
                self.show(failure, for: self.account.failureShownForSeconds)
            }
        }
    }

    func signOut() {
        account.signOut { [weak self] done in
            guard let self else { return }
            if done.boolValue {
                self.show(Words.signedOut, for: self.account.toastShownForSeconds)
            } else {
                self.show(Words.signOutFailed, for: self.account.failureShownForSeconds)
            }
        }
    }

    func askDelete() {
        if shown.deleting == .closed {
            shown.deleting = .asking(failed: false)
        }
    }

    func delete() {
        guard case .asking = shown.deleting else { return }
        shown.deleting = .deleting
        account.deleteAccount { [weak self] done in
            self?.shown.deleting = done.boolValue ? .deleted : .asking(failed: true)
        }
    }

    func closeDelete() {
        if shown.deleting != .deleting {
            shown.deleting = .closed
        }
    }

    func toastGone(_ gone: AccountToast) {
        if toast == gone {
            toast = nil
        }
    }

    private func show(_ text: String, for seconds: Double) {
        toasts += 1
        toast = AccountToast(key: toasts, text: text, shownFor: seconds)
    }
}
