import SwiftUI

struct ServiceIntervalsScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let distances: ClosedRange<Int>
    let problems: (IntervalEntry) -> Set<String>
    let onSave: ([IntervalEntry]) -> Void
    let onBack: () -> Void
    @State private var forms: [IntervalEntry]

    init(
        car: GarageShown.Car,
        distanceSymbol: String,
        distances: ClosedRange<Int>,
        problems: @escaping (IntervalEntry) -> Set<String>,
        onSave: @escaping ([IntervalEntry]) -> Void,
        onBack: @escaping () -> Void
    ) {
        self.car = car
        self.distanceSymbol = distanceSymbol
        self.distances = distances
        self.problems = problems
        self.onSave = onSave
        self.onBack = onBack
        _forms = State(initialValue: car.maintenance.intervals)
    }

    var body: some View {
        let wrong = forms.map(problems)
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(MaintenanceWords.intervals, line: car.name)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    OttoText(MaintenanceWords.intervalsHelp, .body, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.horizontal, OttoSpace.row)
                    ForEach(forms.indices, id: \.self) { at in
                        IntervalBlock(form: $forms[at], problems: wrong[at], distanceSymbol: distanceSymbol, distances: distances)
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
            SolidButton(text: MaintenanceWords.intervalsSave, enabled: wrong.allSatisfy(\.isEmpty)) { onSave(forms) }
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSize.callPillFoot)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct IntervalBlock: View {
    @Binding var form: IntervalEntry
    let problems: Set<String>
    let distanceSymbol: String
    let distances: ClosedRange<Int>

    var body: some View {
        Block(head: CarLogWords.dueItem(form.item), spacing: OttoSpace.near) {
            HStack(alignment: .top, spacing: OttoSpace.gutter) {
                Field(
                    label: MaintenanceWords.intervalsEvery,
                    text: $form.every,
                    keyboard: .numberPad,
                    unit: distanceSymbol,
                    wrong: problems.contains("Every") ? MaintenanceWords.intervalsDistanceWrong(distances, distanceSymbol) : nil
                )
                Field(
                    label: MaintenanceWords.intervalsOrEvery,
                    text: $form.orEvery,
                    keyboard: .numberPad,
                    unit: MaintenanceWords.intervalsMonths,
                    wrong: problems.contains("OrEvery") ? MaintenanceWords.intervalsMonthsWrong : nil
                )
            }
            if problems.contains("Empty") {
                OttoText(MaintenanceWords.intervalsEmpty, .small, color: OttoColors.fault)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}
