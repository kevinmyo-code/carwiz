// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_car_entry.xml,
// and repo_check fails when they differ. Change a word in strings_car_entry.xml, then rerun the script.

extension Words {
    static let vinScan = "Scan VIN"
    static let vinScanning = "Reading the photo"
    static let vinScanHelp = "Take a photo of the VIN on the door jamb, windshield, or papers. The photo stays on your phone."
    static let vinScanFound = "Check it against the car before saving."
    static let vinScanNotFound = "No VIN found in that photo. Get closer, hold still, and try again."
    static let vinScanRefused = "Otto can't open the camera without your permission. Allow it in your phone's settings, or type the VIN."
    static let photoReaderNotReady = "Otto is still getting his photo reader. Try again in a minute, or type it."
    static let sheetCard = "Factory options"
    static let sheetAdd = "Add build sheet"
    static let sheetAddHelp = "The VIN doesn't list options. Paste them from a site such as RealOEM, or take a photo of the window sticker."
    static let sheetPhoto = "Camera"
    static let sheetGallery = "Gallery"
    static let sheetPaste = "Option list"
    static let sheetRead = "Find options"
    static let sheetReading = "Reading the photo"
    static let sheetNone = "No options found. Try a sharper photo, or paste the list."
    static let sheetReview = "Review options"
    static let sheetReviewHelp = "Remove anything that isn't an option."
    static func sheetRemoveOption(_ a1: some CustomStringConvertible) -> String { "Remove \(a1)" }
    static func sheetLeftOut(_ a1: some BinaryInteger) -> String { "\(a1) more lines did not fit." }
    static func sheetAnotherCar(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "This sheet names a different VIN, ending \(a1). Yours ends \(a2)." }
    static let sheetSaveAnyway = "Save anyway"
    static func sheetSeeAll(_ a1: some BinaryInteger) -> String { "See all \(a1)" }
    static let sheetAsBuilt = "As it left the factory. Parts may have changed since."
    static let sheetRemove = "Remove build sheet"
    static let sheetRemoveAsk = "Remove the build sheet?"
    static let sheetRemoveBody = "Otto forgets these options. You can add the sheet again later."
}
