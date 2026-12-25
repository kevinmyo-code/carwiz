import AVFAudio
import Combine
import Foundation
import OttoShared

final class CallModel: ObservableObject {
    @Published private(set) var shown: CallShown?
    @Published private(set) var startedAt: Date?
    @Published var onCallScreen = false
    @Published private(set) var photoTrouble: PhotoTrouble?
    @Published var photoAsked: PhotoSource?
    @Published var chatOpen = false
    @Published private(set) var heldStart: (() -> Void)?
    @Published private(set) var mic = MicAccess.now

    let demoVoice: Bool
    private(set) var opensNew = false
    private let phone: OttoPhone
    private var watch: CallWatch?

    init(phone: OttoPhone) {
        self.phone = phone
        demoVoice = phone.demoVoice
        watch = phone.watch { [weak self] view in
            self?.shown = view.map(CallShown.init(view:))
            if view?.hungUp == true {
                self?.hangUp()
            }
        }
    }

    var live: Bool {
        guard let shown else { return false }
        return !shown.over
    }

    func call() {
        askFirst { [weak self] in
            self?.startCall { mode in self?.phone.start(mode: mode) }
        }
    }

    func callAbout(_ ask: CallAsk) {
        guard !live else {
            type(ask.words)
            returnToCall()
            return
        }
        askFirst { [weak self] in
            self?.startCall { mode in self?.phone.startAsking(mode: mode, ask: ask) }
        }
    }

    func justCheck() {
        askFirst { [weak self] in
            self?.startCall { mode in self?.phone.checkOnly(mode: mode) }
        }
    }

    func chat() {
        askFirst { [weak self] in
            guard let self, self.opensNewCall() else { return }
            self.phone.start(mode: AudioMode.chatonly)
        }
    }

    func agreeToAi() {
        phone.agreeToAi()
        let start = heldStart
        heldStart = nil
        start?()
    }

    func notNow() {
        heldStart = nil
    }

    private func askFirst(_ start: @escaping () -> Void) {
        if phone.agreedToAi {
            start()
        } else {
            heldStart = start
        }
    }

    private func startCall(_ start: @escaping (AudioMode) -> Void) {
        guard opensNewCall() else { return }
        askMic { allowed in
            start(allowed ? AudioMode.speaker : AudioMode.chatonly)
        }
    }

    private func askMic(_ then: @escaping (Bool) -> Void) {
        AVAudioApplication.requestRecordPermission { [weak self] allowed in
            DispatchQueue.main.async {
                self?.mic = MicAccess.now
                then(allowed)
            }
        }
    }

    func checkMic() {
        mic = MicAccess.now
    }

    func openSettings() {
        AppSettings.open()
    }

    private func opensNewCall() -> Bool {
        opensNew = !live
        appear()
        guard opensNew else { return false }
        shown = nil
        startedAt = Date()
        photoTrouble = nil
        return true
    }

    func hangUp() {
        phone.hangUp()
        startedAt = nil
        leave()
    }

    func returnToCall() {
        opensNew = false
        appear()
    }

    private func appear() {
        if !onCallScreen {
            chatOpen = false
        }
        onCallScreen = true
    }

    func leave() {
        photoAsked = nil
        onCallScreen = false
    }

    func switchTo(_ mode: AudioMode) {
        guard mode.spoken else {
            phone.switchTo(mode: mode)
            return
        }
        askMic { [weak self] allowed in
            guard allowed else { return }
            self?.phone.switchTo(mode: mode)
        }
    }

    func mute(_ on: Bool) {
        phone.mute(on: on)
    }

    func attach(_ screens: VoiceScreens) {
        phone.voiceScreens.attach(screens: screens)
    }

    func detachScreens() {
        phone.voiceScreens.detach()
    }

    func type(_ text: String) {
        phone.type(text: text)
    }

    func ask(for source: PhotoSource) {
        guard source == .camera else {
            photoAsked = source
            return
        }
        CameraAccess.open(
            { [weak self] in
                guard let self, self.onCallScreen else { return }
                self.photoAsked = .camera
            },
            refused: { [weak self] in self?.photoTrouble = .cameraRefused }
        )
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
