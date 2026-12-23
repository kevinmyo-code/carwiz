// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_by_hand.xml,
// and repo_check fails when they differ. Change a word in strings_by_hand.xml, then rerun the script.

extension Words {
    static let detailsTitle = "Car details"
    static func detailsMissing(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) detail missing" : "\(count) details missing" }
    static let detailsAllKnown = "Complete"
    static let detailsTold = "Your details"
    static let detailsSaved = "Details saved"
    static let aboutYouName = "Your name"
    static let aboutYouNotSet = "Not set"
    static let aboutYouRemove = "Remove"
    static let aboutYouSaved = "Saved"
    static let aboutYouNameHelp = "Used on calls."
    static let aboutYouNameWrong = "40 characters max."
    static let aboutYouBudgetField = "Repair budget"
    static let aboutYouBudgetWrong = "Enter a whole number, such as 500."
    static let aboutYouShopName = "Shop name"
    static let aboutYouShopPlace = "Location (optional)"
    static let rememberAdd = "Add note"
    static let rememberWhat = "Note"
    static let rememberAbout = "About"
    static let rememberAboutYou = "You"
    static let rememberTooLong = "140 characters max."
    static let rememberLongNumber = "Leave out phone and card numbers."
    static let rememberVin = "Leave out the VIN. It has its own place on the Car page."
    static let rememberMacAddress = "Leave out device addresses."
    static let rememberDuplicate = "Already saved."
    static let rememberFailed = "Couldn't save. Try again."
    static let carAlerts = "Car alerts"
    static let carAlertsAbout = "A notification when the car sets a code or runs hot while you drive. Off means no warning, also for an overheating engine."
}
