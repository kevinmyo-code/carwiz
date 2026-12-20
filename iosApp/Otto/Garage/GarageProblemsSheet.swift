import SwiftUI

struct GarageProblemsSheet: View {
    let problems: [GarageShown.Problem]
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: Words.garageProblemTitle, onDismiss: onDismiss) {
            ForEach(problems.indices, id: \.self) { index in
                OttoText(line(problems[index]), .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } buttons: {
            SolidButton(text: Words.close, action: onDismiss)
        }
    }

    private func line(_ problem: GarageShown.Problem) -> String {
        switch problem {
        case .unreadable:
            return Words.garageProblemUnreadable
        case let .vinNotRead(car, saved):
            return Words.garageProblemVinNotRead(car, saved)
        case let .detailsNotRead(car, saved):
            return Words.garageProblemDetailsNotRead(car, saved)
        }
    }
}
