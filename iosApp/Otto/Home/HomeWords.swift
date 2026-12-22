enum HomeWords {
    static let noCar = Words.homeNoCar
    static let noCarLine = Words.homeNoCarLine
    static let liveDataLine = Words.homeLiveDataLine
    static let driveHistoryLine = Words.homeDriveHistoryLine

    static func codes(_ scan: LastScan?) -> String {
        guard let scan else { return Words.healthNotScanned }
        switch scan.codesCount {
        case nil:
            return Words.homeCodesNotRead
        case 0?:
            return Words.homeNoCodes
        case let count?:
            return Words.healthCodes(count)
        }
    }

    static func status(_ car: GarageShown.Car) -> String? {
        if case let .stillChecking(scanned, ready, supported) = car.health {
            return Words.homeStillChecking(GarageWords.ago(scanned), ready, supported)
        }
        let scanned = car.lastScan.map { GarageWords.ago($0.scanned) }
        let odometer = car.about.odometer.map(AboutCarWords.odometer)
        switch (scanned, odometer) {
        case let (scanned?, odometer?):
            return Words.homeScannedOdometer(scanned, odometer)
        case let (scanned?, nil):
            return Words.codesScanned(scanned)
        case let (nil, odometer):
            return odometer
        }
    }
}
