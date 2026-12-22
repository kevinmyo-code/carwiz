import Combine
import Foundation
import OttoShared

final class DebugLogModel: ObservableObject {
    @Published var file: SharedFile?
    @Published private(set) var notShared: Int64?

    private let phone: OttoPhone
    private var writing = false
    private var failures: Int64 = 0

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func share() {
        guard !writing, file == nil else { return }
        writing = true
        phone.shareDebugLog { [weak self] path in
            self?.written(path)
        }
    }

    func notSharedGone(_ key: Int64) {
        if notShared == key {
            notShared = nil
        }
    }

    private func written(_ path: String?) {
        writing = false
        if let path {
            file = SharedFile(url: URL(fileURLWithPath: path))
        } else {
            failures += 1
            notShared = failures
        }
    }
}
