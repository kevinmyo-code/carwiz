import OttoShared

enum CallWords {
    static let start = Words.callOtto
    static let back = Words.homeReturn
    static let aboutAnother = Words.homeCallAboutAnother

    static func call(live: Bool) -> String {
        live ? back : start
    }

    static func about(_ name: String) -> String {
        Words.homeCallAbout(name)
    }

    static let cantTalk = Words.callAccountStopped

    static let micOff = Words.callMicOff

    static func micHowToAllow(_ access: MicAccess) -> String? {
        switch access {
        case .allowed: nil
        case .askAgain: Words.callMicAskAgain
        case .inSettings: "Allow the microphone for Otto in the app settings, then tap Speaker."
        }
    }

    static let photo = Words.callPhoto
    static let takePhoto = Words.callPhotoCamera
    static let choosePhoto = Words.callPhotoGallery
    static let photoSent = Words.callPhotoSent

    static func photoTrouble(_ trouble: PhotoTrouble) -> String {
        switch trouble {
        case .unreadable: Words.callPhotoUnreadable
        case .callOver: Words.callPhotoCallOver
        case .cameraRefused: Words.callPhotoCameraRefused
        }
    }

    static func broken(_ broken: CallBreak) -> String {
        broken == CallBreak.neverconnected ? Words.callNeverConnected : Words.callBrokeOff
    }

    static func brokenLine(_ broken: CallBreak) -> String {
        broken == CallBreak.neverconnected ? Words.callNeverConnectedLine : Words.callBrokeOffLine
    }

    static func stopped(_ stop: AccountStop) -> String {
        switch stop {
        case AccountStop.appunconfirmed: Words.callAccountAppUnconfirmed
        default: Words.callAccountTryLater
        }
    }
}
