import Foundation

enum ArcLight: Int {
    case inner
    case outer

    func level(after seconds: Double) -> Double {
        let place = max(0, seconds).truncatingRemainder(dividingBy: OttoMotion.loop) / OttoMotion.loop
        let lights = ArcLight.firstLights + Double(rawValue) * ArcLight.apart
        let looping = place < ArcLight.fades
            ? ArcLight.share(of: place - lights, in: ArcLight.lightsOver)
            : 1 - ArcLight.share(of: place - ArcLight.fades, in: 1 - ArcLight.fades)
        let level = ArcLight.dim + (1 - ArcLight.dim) * looping
        return 1 + (level - 1) * ArcLight.share(of: seconds, in: OttoMotion.leave)
    }

    private static func share(of place: Double, in length: Double) -> Double {
        FastOutSlowIn.value(place / length)
    }

    private static let dim = 0.2
    private static let firstLights = 0.1
    private static let lightsOver = 0.2
    private static let apart = 0.2
    private static let fades = 0.75
}
