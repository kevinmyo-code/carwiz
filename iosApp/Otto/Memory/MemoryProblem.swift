enum MemoryProblem: String {
    case blank = "Blank"
    case tooLong = "TooLong"
    case longNumber = "LongNumber"
    case vin = "Vin"
    case macAddress = "MacAddress"
    case duplicate = "Duplicate"
    case notSaved = "NotSaved"

    init(key: String) {
        guard let problem = MemoryProblem(rawValue: key) else {
            preconditionFailure("no memory problem named \(key)")
        }
        self = problem
    }

    var words: String? {
        switch self {
        case .blank: nil
        case .tooLong: Words.rememberTooLong
        case .longNumber: Words.rememberLongNumber
        case .vin: Words.rememberVin
        case .macAddress: Words.rememberMacAddress
        case .duplicate: Words.rememberDuplicate
        case .notSaved: Words.rememberFailed
        }
    }
}
