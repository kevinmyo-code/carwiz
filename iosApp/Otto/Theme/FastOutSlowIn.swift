import Foundation

enum FastOutSlowIn {
    static func value(_ progress: Double) -> Double {
        let t = min(max(progress, 0), 1)
        var low = 0.0
        var high = 1.0
        for _ in 0..<24 {
            let middle = (low + high) / 2
            if curve(middle, first: 0.4, second: 0.2) < t {
                low = middle
            } else {
                high = middle
            }
        }
        return curve((low + high) / 2, first: 0, second: 1)
    }

    private static func curve(_ s: Double, first: Double, second: Double) -> Double {
        let rest = 1 - s
        return 3 * rest * rest * s * first + 3 * rest * s * s * second + s * s * s
    }
}
