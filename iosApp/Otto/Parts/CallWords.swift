import OttoShared

enum CallWords {
    static let start = "Call Otto"
    static let back = "Return to call"
    static let aboutAnother = "About another car"

    static func call(live: Bool) -> String {
        live ? back : start
    }

    static func about(_ name: String) -> String {
        "About \(name)"
    }

    static let cantTalk = "Otto can't talk right now"

    static let photoSent = "Photo sent to Otto"

    static func stopped(_ stop: AccountStop) -> String {
        switch stop {
        case AccountStop.cartesiacredits: "The voice service (Cartesia) is out of credits. Top up at play.cartesia.ai."
        case AccountStop.bedrockcredits: "The model service (Amazon Bedrock) is out of credits. Check billing in the AWS console."
        case AccountStop.bedrockquota: "The model service (Amazon Bedrock) hit its usage limit. Check its quotas in the AWS console."
        default: "The model service (Amazon Bedrock) refused Otto's key. Check model access in the AWS console."
        }
    }
}
