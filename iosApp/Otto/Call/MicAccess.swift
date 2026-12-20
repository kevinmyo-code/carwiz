import AVFAudio

enum MicAccess {
    case allowed
    case askAgain
    case inSettings

    static var now: MicAccess {
        switch AVAudioApplication.shared.recordPermission {
        case .granted: .allowed
        case .undetermined: .askAgain
        case .denied: .inSettings
        @unknown default: .inSettings
        }
    }
}
