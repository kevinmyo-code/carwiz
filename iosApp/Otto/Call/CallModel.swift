import AVFAudio
import Combine
import Foundation
import OttoShared

final class CallModel: ObservableObject {
    @Published private(set) var shown: CallShown?
    @Published private(set) var startedAt: Date?
    @Published var onCallScreen = false

    let demoVoice: Bool
    private let phone: OttoPhone
    private var watch: CallWatch?

    init(phone: OttoPhone) {
        self.phone = phone
        demoVoice = phone.demoVoice
        watch = phone.watch { [weak self] view in
            self?.shown = view.map(CallShown.init(view:))
        }
    }

    var live: Bool {
        guard let shown else { return false }
        return !shown.over
    }

    func call() {
        startCall { [weak self] mode in self?.phone.start(mode: mode) }
    }

    func justCheck() {
        startCall { [weak self] mode in self?.phone.checkOnly(mode: mode) }
    }

    private func startCall(_ start: @escaping (AudioMode) -> Void) {
        onCallScreen = true
        guard !live else { return }
        startedAt = Date()
        AVAudioApplication.requestRecordPermission { allowed in
            DispatchQueue.main.async {
                start(allowed ? AudioMode.speaker : AudioMode.chatonly)
            }
        }
    }

    func hangUp() {
        phone.hangUp()
        startedAt = nil
        onCallScreen = false
    }

    func leave() {
        onCallScreen = false
    }

    func switchTo(_ mode: CallMode) {
        phone.switchTo(mode: mode.audioMode)
    }

    func mute(_ on: Bool) {
        phone.mute(on: on)
    }

    func type(_ text: String) {
        phone.type(text: text)
    }
}
