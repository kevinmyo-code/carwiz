// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_by_hand.xml,
// and repo_check fails when they differ. Change a word in strings_by_hand.xml, then rerun the script.

extension Words {
    static let detailsTitle = "Car details"
    static func detailsMissing(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) detail missing" : "\(count) details missing" }
    static let detailsAllKnown = "All details known"
    static let detailsTold = "What you told Otto"
    static let detailsSaved = "Details saved"
    static let aboutYouName = "Your name"
    static let aboutYouNotSet = "Not set"
    static let aboutYouRemove = "Remove"
    static let aboutYouSaved = "Saved"
    static let aboutYouNameHelp = "Otto calls you this."
    static let aboutYouNameWrong = "Use 40 characters or fewer."
    static let aboutYouBudgetField = "Most you'd spend on a repair"
    static let aboutYouBudgetWrong = "Use a whole number, like 500."
    static let aboutYouShopName = "Shop name"
    static let aboutYouShopPlace = "Where it is, optional"
    static let rememberAdd = "Add something to remember"
    static let rememberWhat = "What should Otto remember?"
    static let rememberAbout = "About"
    static let rememberAboutYou = "You"
    static let rememberTooLong = "Keep it to 140 characters."
    static let rememberLongNumber = "Leave out phone and card numbers."
    static let rememberVin = "Leave out the VIN. It has its own place on the Car page."
    static let rememberMacAddress = "Leave out device addresses."
    static let rememberDuplicate = "Otto already remembers this."
    static let rememberFailed = "Couldn't save that. Try again."
    static let carAlerts = "Car alerts"
    static let carAlertsAbout = "A notification when the car sets a code or runs hot while you drive. Off means no warning, also for an overheating engine."
}
