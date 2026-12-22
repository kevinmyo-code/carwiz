import CoreGraphics

enum OttoSpace {
    static let lines: CGFloat = 2
    static let tight: CGFloat = 4
    static let near: CGFloat = 8
    static let apart: CGFloat = 10
    static let edge: CGFloat = 12
    static let row: CGFloat = 12
    static let gutter: CGFloat = 16
    static let block: CGFloat = 20
    static let section: CGFloat = 24
}

enum OttoStroke {
    static let rule: CGFloat = 1
    static let control: CGFloat = 1.5
    static let ring: CGFloat = 2
    static let selectedRing: CGFloat = 2.5
    static let ringOn: CGFloat = 7
    static let trace: CGFloat = 2.5
    static let sparkline: CGFloat = 2
}

enum OttoRadius {
    static let block: CGFloat = 28
    static let tile: CGFloat = 24
    static let field: CGFloat = 16
    static let thumbnail: CGFloat = 12
    static let paperPanel: CGFloat = 16
    static let paper: CGFloat = 12
}

enum OttoSize {
    static let touch: CGFloat = 48
    static let icon: CGFloat = 24
    static let chevron: CGFloat = 20
    static let topBar: CGFloat = 56
    static let backInset: CGFloat = 4
    static let chip: CGFloat = 24
    static let chipPadding: CGFloat = 10
    static let button: CGFloat = 48
    static let footButton: CGFloat = 52
    static let buttonPadding: CGFloat = 20
    static let buttonMark: CGFloat = 20
    static let appleButton: CGFloat = 52
    static let field: CGFloat = 56
    static let listRow: CGFloat = 56
    static let switchRow: CGFloat = 60
    static let optionRow: CGFloat = 60
    static let radio: CGFloat = 24
    static let tickBox: CGFloat = 28
    static let marker: CGFloat = 56
    static let thumbnail: CGFloat = 56
    static let foundRow: CGFloat = 56
    static let lamp: CGFloat = 10
    static let liveChart: CGFloat = 150
    static let sparkline: CGFloat = 34
    static let statusIcon: CGFloat = 30
    static let carHealthIcon: CGFloat = 18
    static let segmented: CGFloat = 48
    static let segmentedInset: CGFloat = 4
    static let picker: CGFloat = 48
    static let pickerLeading: CGFloat = 18
    static let pickerTrailing: CGFloat = 14
    static let pickerChevron: CGFloat = 18
    static let menuWidth: CGFloat = 220
    static let menuRow: CGFloat = 52
    static let menuPadding: CGFloat = 18
    static let callKey: CGFloat = 58
    static let callKeyIcon: CGFloat = 26
    static let photoWidth: CGFloat = 168
    static let photoHeight: CGFloat = 112
    static let hangUpPill: CGFloat = 68
    static let hangUpIcon: CGFloat = 32
    static let sendKey: CGFloat = 56
    static let cardDot: CGFloat = 44
    static let cardDotIcon: CGFloat = 22
    static let callDial: CGFloat = 64
    static let callPill: CGFloat = 76
    static let callPillIcon: CGFloat = 46
    static let callPillPadding: CGFloat = 18
    static let callPillGap: CGFloat = 14
    static let callPillFoot: CGFloat = 14
    static let callBar: CGFloat = 52
    static let callBarSides: CGFloat = 18
    static let callBlock: CGFloat = 168
    static let callBlockPadding: CGFloat = 24
    static let dialMark: CGFloat = 248
    static let segment: CGFloat = 8
    static let gaugeSegment: CGFloat = 10
}
