// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_car_3d.xml,
// and repo_check fails when they differ. Change a word in strings_car_3d.xml, then rerun the script.

extension Words {
    static let car3dFrontLeft = "Front left tire"
    static let car3dFrontRight = "Front right tire"
    static let car3dRearLeft = "Rear left tire"
    static let car3dRearRight = "Rear right tire"
    static let car3dHood = "Under the hood"
    static let car3dWindshield = "Windshield"
    static let car3dHeadlightLeft = "Left headlight"
    static let car3dHeadlightRight = "Right headlight"
    static let car3dTailLeft = "Left tail light"
    static let car3dTailRight = "Right tail light"
    static func car3dOf(_ a1: some CustomStringConvertible) -> String { "3D car of \(a1)" }
    static let car3dReload = "Load the 3D car again"
    static let car3dShow = "Show the 3D car"
    static let car3dShowPhoto = "Show my photo"
    static let car3dPaintPick = "Pick your car's color"
    static let car3dPaintChange = "Change the color"
    static let car3dPaintTitle = "What color is your car?"
    static let car3dPaintBlack = "Black"
    static let car3dPaintWhite = "White"
    static let car3dPaintSilver = "Silver"
    static let car3dPaintDeepRed = "Deep red"
    static let car3dPaintDarkBlue = "Dark blue"
    static let car3dPaintForestGreen = "Forest green"
    static let car3dPaintOrange = "Orange"
}
