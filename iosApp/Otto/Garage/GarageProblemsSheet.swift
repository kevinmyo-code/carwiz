import SwiftUI

struct GarageProblemsSheet: View {
    let problems: [GarageShown.Problem]
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: "Otto could not read all of your saved garage", onDismiss: onDismiss) {
            ForEach(problems.indices, id: \.self) { index in
                OttoText(line(problems[index]), .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } buttons: {
            SolidButton(text: "Close", action: onDismiss)
        }
    }

    private func line(_ problem: GarageShown.Problem) -> String {
        switch problem {
        case .unreadable:
            return "The garage file on this phone could not be read, so Otto started an empty garage. Otto kept a copy of the old file."
        case let .vinNotRead(car, saved):
            return "The VIN saved for \(car), \(saved), is not a valid VIN, so Otto left it out. Otto kept a copy of the old file."
        case let .detailsNotRead(car, saved):
            return "Otto could not read the details saved for \(car), so it left them out: \(saved). Otto kept a copy of the old file."
        }
    }
}
