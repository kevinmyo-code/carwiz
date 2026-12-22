// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_car_entry.xml,
// and repo_check fails when they differ. Change a word in strings_car_entry.xml, then rerun the script.

extension Words {
    static let vinScan = "Scan with camera"
    static let vinScanning = "Reading the photo"
    static let vinScanHelp = "Take a photo of the VIN on the door jamb, through the windscreen, or on the papers. The photo stays on your phone."
    static let vinScanFound = "Check it against the car before you save."
    static let vinScanNotFound = "No VIN found in that photo. Get closer, hold still, and try again."
    static let vinScanRefused = "Otto can't open the camera without your permission. Allow it in your phone's settings, or type the VIN."
    static let photoReaderNotReady = "Otto is still getting his photo reader. Try again in a minute, or type it."
    static let sheetCard = "Factory options"
    static let sheetAdd = "Add its build sheet"
    static let sheetAddHelp = "The VIN doesn't hold the options. Copy them from a site such as RealOEM, or take a photo of the window sticker."
    static let sheetPhoto = "Take a photo"
    static let sheetGallery = "Choose a photo"
    static let sheetPaste = "Paste the option list"
    static let sheetRead = "Find the options"
    static let sheetReading = "Reading the photo"
    static let sheetNone = "Otto found no options in that. Try a sharper photo, or paste the list."
    static let sheetReview = "Check the options"
    static let sheetReviewHelp = "Remove any line that isn't an option."
    static func sheetRemoveOption(_ a1: some CustomStringConvertible) -> String { "Remove \(a1)" }
    static func sheetLeftOut(_ a1: some BinaryInteger) -> String { "\(a1) more lines did not fit." }
    static func sheetAnotherCar(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "This sheet names a different VIN, ending \(a1). Yours ends \(a2)." }
    static let sheetSaveAnyway = "It is this car"
    static func sheetSeeAll(_ a1: some BinaryInteger) -> String { "See all \(a1)" }
    static let sheetAsBuilt = "This is how it left the factory. Parts may have been changed since."
    static let sheetRemove = "Remove the build sheet"
    static let sheetRemoveAsk = "Remove the build sheet?"
    static let sheetRemoveBody = "Otto forgets these options. You can add the sheet again later."
}
