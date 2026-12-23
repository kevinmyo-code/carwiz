import Foundation
import OttoShared

final class VoiceSettings: NSObject, PhoneSettings {
    private let push: PushModel
    private let helpImprove: HelpImproveModel
    private let memory: MemoryModel

    init(push: PushModel, helpImprove: HelpImproveModel, memory: MemoryModel) {
        self.push = push
        self.helpImprove = helpImprove
        self.memory = memory
    }

    func lookLikeThePhone() { look(.followSystem) }

    func lookDark() { look(.dark) }

    func lookLight() { look(.light) }

    func chooseRecallAlerts(on: Bool) { push.chooseRecallAlerts(on) }

    func chooseCarAlerts(on: Bool) { push.chooseCarAlerts(on) }

    func chooseHelpImprove(on: Bool) { helpImprove.choose(on) }

    func chooseRemembers(on: Bool) { memory.remember(on) }

    private func look(_ appearance: Appearance) {
        UserDefaults.standard.set(appearance.rawValue, forKey: Appearance.storageKey)
    }
}
