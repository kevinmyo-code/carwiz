import AVFAudio
import Combine
import Foundation
import OttoShared

final class CallModel: ObservableObject {
    @Published private(set) var shown: CallShown?
    @Published private(set) var startedAt: Date?
    @Published var onCallScreen = false
    @Published private(set) var photoTrouble: PhotoTrouble?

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

    var liveVoice: Bool {
        phone.speaksLive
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

    func chat() {
        guard opensNewCall() else { return }
        phone.start(mode: AudioMode.chatonly)
    }

    private func startCall(_ start: @escaping (AudioMode) -> Void) {
        guard opensNewCall() else { return }
        AVAudioApplication.requestRecordPermission { allowed in
            DispatchQueue.main.async {
                start(allowed ? AudioMode.speaker : AudioMode.chatonly)
            }
        }
    }

    private func opensNewCall() -> Bool {
        onCallScreen = true
        guard !live else { return false }
        startedAt = Date()
        photoTrouble = nil
        return true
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

    func photoChosen(_ read: @escaping () async throws -> Data) {
        Task { @MainActor [weak self] in
            do {
                let jpeg = try await read()
                self?.send(jpeg)
            } catch {
                self?.photoTrouble = .unreadable
            }
        }
    }

    private func send(_ jpeg: Data) {
        switch phone.show(jpeg: jpeg) {
        case PhotoOutcome.sent: photoTrouble = nil
        case PhotoOutcome.callover: photoTrouble = .callOver
        default: photoTrouble = .unreadable
        }
    }
}
