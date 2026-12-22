import SwiftUI

struct DriveHistoryScreen: View {
    let shown: DriveHistoryShown
    let calendar: (DateComponents) -> DriveHistoryShown.CalendarMonth?
    let onPickDay: (DriveHistoryShown.CalendarDay) -> Void
    let onPickReading: (DriveHistoryShown.Reading) -> Void
    let onBack: () -> Void
    var startsPicking = false

    @State private var picking = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(DriveWords.title, line: DriveWords.line)
                ScrollView {
                    LoadedList(loading: loading) {
                        page
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if picking, case let .day(day) = shown {
                DriveCalendarSheet(
                    picked: day.date,
                    calendar: calendar,
                    onPick: { picked in
                        picking = false
                        onPickDay(picked)
                    },
                    onDismiss: { picking = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear { picking = startsPicking }
    }

    private var loading: Bool {
        if case .loading = shown {
            return true
        }
        return false
    }

    @ViewBuilder
    private var page: some View {
        switch shown {
        case .loading:
            EmptyView()
        case .noDrives:
            Block {
                OttoText(DriveWords.empty, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
        case let .day(day):
            DayButton(date: day.date, action: { picking = true })
            DayBlock(day: day, onPickReading: onPickReading)
            DrivesBlock(day: day)
        }
    }
}

private struct DayButton: View {
    let date: DateComponents
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: OttoSpace.near) {
                OttoText(DriveWords.dayAndDate(date), .heading)
                    .lineLimit(1)
                Punched(icon: .down, size: OttoSize.pickerChevron)
                    .foregroundStyle(OttoColors.ink)
            }
            .padding(.leading, OttoSize.pickerLeading)
            .padding(.trailing, OttoSize.pickerTrailing)
            .frame(minHeight: OttoSize.picker)
            .background(OttoColors.card, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(DriveWords.dayAndDate(date))
        .accessibilityHint(DriveWords.pickDay)
    }
}

private struct DayBlock: View {
    let day: DriveHistoryShown.Day
    let onPickReading: (DriveHistoryShown.Reading) -> Void

    var body: some View {
        Block(head: DriveWords.dayHead(day.date, drives: day.drives.count), spacing: OttoSpace.gutter) {
            ReadingChips(readings: day.readings, onPick: onPickReading)
            if let average = day.average {
                HStack(alignment: .lastTextBaseline, spacing: OttoSpace.near) {
                    OttoText(average.value, .figure)
                    OttoText(DriveWords.average(average.unit), .subtitle, color: OttoColors.muted)
                }
                .accessibilityElement(children: .combine)
            }
            if let chart = day.chart {
                DriveChartPlot(chart: chart)
                if !chart.marks.isEmpty {
                    CodeSetLegend()
                }
            }
            if day.unreadable > 0 {
                OttoText(DriveWords.unreadable(day.unreadable), .small, color: OttoColors.muted)
            }
        }
    }
}

private struct ReadingChips: View {
    let readings: [DriveHistoryShown.Reading]
    let onPick: (DriveHistoryShown.Reading) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: OttoSpace.near) {
                ForEach(readings) { reading in
                    Button(action: { onPick(reading) }) {
                        OttoText(reading.name, .button, color: reading.picked ? OttoColors.onInk : OttoColors.ink)
                            .lineLimit(1)
                            .padding(.horizontal, OttoSize.buttonPadding)
                            .frame(minHeight: OttoSize.button)
                            .background(reading.picked ? OttoColors.ink : OttoColors.sunk, in: Capsule())
                            .contentShape(Capsule())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(reading.picked ? .isSelected : [])
                }
            }
        }
    }
}

private struct CodeSetLegend: View {
    var body: some View {
        HStack(spacing: OttoSpace.near) {
            Lamp(color: OttoColors.warning)
            OttoText(DriveWords.codeSetLegend, .small, color: OttoColors.muted)
        }
    }
}

private struct DrivesBlock: View {
    let day: DriveHistoryShown.Day

    var body: some View {
        Block(spacing: 0) {
            ForEach(Array(day.drives.enumerated()), id: \.element.id) { index, drive in
                LogRow(ruled: index > 0) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        OttoText(DriveWords.times(drive), .heading)
                        OttoText(DriveWords.length(drive, symbol: day.distanceSymbol), .small, color: OttoColors.muted)
                        ForEach(drive.codesSet) { set in
                            OttoText(DriveWords.codeSet(set), .label, color: OttoColors.fault)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        }
    }
}
