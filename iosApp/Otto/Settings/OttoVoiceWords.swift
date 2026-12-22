import OttoShared

extension OttoVoice {
    var title: String {
        switch self {
        case OttoVoice.singaporean: Words.voiceSingaporean
        default: Words.voiceStandard
        }
    }

    var about: String {
        switch self {
        case OttoVoice.singaporean: Words.voiceSingaporeanAbout
        default: Words.voiceStandardAbout
        }
    }
}
