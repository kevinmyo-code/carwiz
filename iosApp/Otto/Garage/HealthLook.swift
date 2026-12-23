extension GarageShown.Health {
    var inTrouble: Bool {
        if case .trouble = self {
            return true
        }
        return false
    }

    var icon: OttoIcon? {
        switch self {
        case .trouble:
            return .engine
        case .clear:
            return .check
        case .notScanned, .stillChecking, .incomplete:
            return nil
        }
    }
}
