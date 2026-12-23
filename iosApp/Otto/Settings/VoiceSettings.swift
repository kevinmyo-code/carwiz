import Foundation
import OttoShared

final class VoiceSettings: NSObject, PhoneSettings {
    private let push: PushModel
    private let helpImprove: HelpImproveModel
    private let memory: MemoryModel
    private let ottoVoice: OttoVoiceModel

    init(push: PushModel, helpImprove: HelpImproveModel, memory: MemoryModel, ottoVoice: OttoVoiceModel) {
        self.push = push
        self.helpImprove = helpImprove
        self.memory = memory
        self.ottoVoice = ottoVoice
    }

    func lookLikeThePhone() { look(.followSystem) }

    func lookDark() { look(.dark) }

    func lookLight() { look(.light) }

    func chooseRecallAlerts(on: Bool) { push.chooseRecallAlerts(on) }

    func chooseCarAlerts(on: Bool) { push.chooseCarAlerts(on) }

    func chooseHelpImprove(on: Bool) { helpImprove.choose(on) }

    func chooseRemembers(on: Bool) { memory.remember(on) }

    func chooseVoice(voice: OttoVoice) { ottoVoice.choose(voice) }

    private func look(_ appearance: Appearance) {
        UserDefaults.standard.set(appearance.rawValue, forKey: Appearance.storageKey)
    }
}
