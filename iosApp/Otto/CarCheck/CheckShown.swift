import Foundation

struct CheckShown {
    enum Reason: String {
        case buying = "Buying"
        case friend = "Friend"
        case other = "Other"
    }

    struct Entry {
        let text: String
        let trouble: Trouble?
    }

    enum Trouble {
        case notAVin
        case ownCar(id: String, name: String)
    }

    enum Step {
        case waiting
        case lookingUp
        case reading
        case readFailed(problem: String)
        case noneNamed
        case notFinished
        case lastInOwnCar(name: String)
        case readOwnCar(id: String, name: String)
    }

    enum Headline {
        case vinsDiffer
        case permanentCodes(String)
        case justCleared
        case clearedDistance(Distance)
        case clearedDrives(Int)
        case activeCodes(Int, buying: Bool)
        case pendingCodes(Int)
        case codesNotRead
        case vinUnknown(typed: Bool)
        case lookupFailed
        case recalls(Int, cars: String)
        case stillLooking(car: String)
        case nothingFound(SoFar)
    }

    enum SoFar: String {
        case readBuying = "ReadBuying"
        case readHelping = "ReadHelping"
        case partlyRead = "PartlyRead"
        case vinOnly = "VinOnly"
        case partlyVin = "PartlyVin"
    }

    enum Fix: String {
        case lookUpAgain = "LookUpAgain"
        case fixVin = "FixVin"
    }

    struct Distance {
        let distance: Int
        let symbol: String
    }

    struct DifferingVins {
        let typed: String
        let fromCar: String
        let canFix: Bool
    }

    struct VinSays {
        let vin: String
        let decoded: Decoded?
        var lookupTrouble: LookupTrouble? = nil
        var canLookUpAgain = false
    }

    enum LookupTrouble: String {
        case noAnswer = "NoAnswer"
        case noSuchVin = "NoSuchVin"
    }

    struct Decoded {
        let build: CarBuild
        let trim: String?
        let warnings: [String]
    }

    struct CarSays {
        let codes: [FoundCode]?
        let storedNotRead: Bool
        let bmwNotRead: Bool
        let selfChecks: SelfChecks?
        let sinceClear: SinceClear?
        let mileage: Mileage
        let vinNote: VinNote?
    }

    struct FoundCode {
        let code: String
        let pending: Bool
        let meaning: String
        var repair: CodeRepair? = nil
    }

    struct CodeRepair {
        let causes: [String]
        let fix: String
        let costLow: Int
        let costHigh: Int
    }

    struct SelfChecks {
        let unfinished: Int
        let supported: Int
    }

    enum SinceClear {
        case notRead
        case driven(Distance, atLeast: Bool)
        case drives(Int, atLeast: Bool)
    }

    enum Mileage {
        case read(Distance)
        case notReported
        case notRead
    }

    enum VinNote: String {
        case matches = "Matches"
        case differs = "Differs"
        case notRead = "NotRead"
    }

    struct Reports {
        let cars: String
        let answer: Answer
    }

    enum Answer {
        case found(recalls: Int, complaints: [Complaints])
        case looking(car: String)
        case notListed
        case failed
    }

    struct Complaints: Identifiable {
        let part: String
        let count: Int

        var id: String { part }
    }

    enum SiteName: String {
        case recallsOnThisCar = "RecallsOnThisCar"
        case theftAndSalvage = "TheftAndSalvage"
        case titleHistory = "TitleHistory"
    }

    struct Site: Identifiable {
        let name: SiteName
        let url: URL

        var id: SiteName { name }
    }

    struct Car {
        let name: String?
        let shortName: String?
        let headline: Headline
        let alarm: Bool
        let fix: Fix?
        let differingVins: DifferingVins?
        let canKeepVin: Bool
        let vinSays: VinSays?
        let carSays: CarSays?
        let reports: Reports?
        let asksReason: Bool
        let sites: [Site]
    }

    let reason: Reason
    let callLive: Bool
    let entry: Entry?
    let step: Step
    let found: Car?

    static let start = CheckShown(reason: .buying, callLive: false, entry: Entry(text: "", trouble: nil), step: .waiting, found: nil)
}
