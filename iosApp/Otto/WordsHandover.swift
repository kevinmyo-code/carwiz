// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_handover.xml,
// and repo_check fails when they differ. Change a word in strings_handover.xml, then rerun the script.

extension Words {
    static let giveCar = "Give to the new owner"
    static let giveCarLine = "A link that puts this car in their Otto"
    static let giveIntro = "Sold the car? Send its history to the new owner's Otto."
    static let giveMoves = "What the new owner gets"
    static let giveMovesCar = "VIN, make, model, year, and mileage"
    static let giveMovesScans = "Scans and trouble codes"
    static let giveMovesWork = "Repairs and services, with dates and mileage"
    static let giveStays = "What stays with you"
    static let giveStaysYou = "Your name for the car, your calls, photos, and drives"
    static let giveStaysDetails = "What you paid, who did the work, and your notes"
    static let giveStaysOtto = "Otto's diagnoses and what he remembers"
    static let giveServer = "Our server keeps a locked copy that it cannot open. It deletes the copy once the new owner has the car, when you cancel, or after 7 days at most."
    static let giveCare = "Anyone who has the link can take the history, so send it only to the new owner."
    static let giveMake = "Make the link"
    static let giveBusy = "One moment"
    static let giveWaiting = "Waiting for the new owner"
    static func giveUntil(_ a1: some CustomStringConvertible) -> String { "The link works once, until \(a1)." }
    static let giveSend = "Send the link"
    static let giveCancel = "Cancel the link"
    static func giveMessage(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Here is the history of the \(a1) for your Otto. Open this link on your phone: \(a2)" }
    static let giveTaken = "The new owner is adding it"
    static let giveTakenLine = "Their phone has not saved the car yet. Keep your copy until it has."
    static let giveCheck = "Check again"
    static let giveReceived = "The new owner has it"
    static let giveReceivedLine = "Your copy is still here. Delete it when you no longer need it."
    static let giveDelete = "Delete from my garage"
    static let giveNoAnswer = "Otto could not reach the server. Try again."
    static let giveTooMany = "You have too many links waiting. Cancel one first."
    static let takeTitle = "A car for your garage"
    static let takeIntro = "The seller sent you this car's history."
    static let takeOpening = "Opening the link"
    static let takeNoVin = "The seller has no VIN for this car"
    static let takeCompare = "Compare the VIN with the one on the car. The seller typed in the services and repairs, and Otto did not check them."
    static func takeEntries(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) service or repair" : "\(count) services and repairs" }
    static func takeReal(_ a1: some CustomStringConvertible) -> String { "Sent \(a1) from a phone that runs the real Otto app" }
    static func takeNotConfirmed(_ a1: some CustomStringConvertible) -> String { "Sent \(a1). Otto could not confirm that the real Otto app sent it." }
    static func takeJoins(_ a1: some CustomStringConvertible) -> String { "You already have this car as \(a1). The history goes into it, and nothing of yours is lost." }
    static let takeAdd = "Add this car"
    static let takeAddHistory = "Add the history"
    static let takeAdding = "Adding the car"
    static let takeNotNow = "Not now"
    static let takeTryAgain = "Try again"
    static let takeClose = "Close"
    static let takeGone = "This link has ended"
    static let takeGoneLine = "The seller cancelled it, or it is more than 6 days old. Ask the seller for a new one."
    static let takeTaken = "Someone already took this car"
    static let takeTakenLine = "A link works once. If it was not you, ask the seller for a new one."
    static let takeOwn = "This is your own link"
    static let takeOwnLine = "Send it to the new owner. It still works for them."
    static let takeAfterCall = "You can add this car after the call."
    static let takeUnreadable = "Otto could not read this car"
    static let takeUnreadableLine = "The link is damaged, or a newer Otto made it. Update Otto and open the link again."
    static let takeOffline = "No connection"
    static let takeOfflineLine = "Otto could not reach the server. The link still works."
    static func carFromEarlierOwner(_ a1: some CustomStringConvertible) -> String { "Includes history from an earlier owner, added \(a1)" }
    static func shareEarlierOwner(_ a1: some CustomStringConvertible) -> String { "Includes history from an earlier owner, received \(a1)" }
}
