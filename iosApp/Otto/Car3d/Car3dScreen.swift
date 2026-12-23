import SwiftUI

struct Car3dScreen: View {
    let car: String
    let shown: Car3dShown
    let history: (String) -> SpotHistory?
    let onPhotograph: () -> Void
    let onBuild: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
                if shown.files != nil {
                    TextButton(text: Words.car3dPhotos, action: onPhotograph)
                }
            }
            ScreenTitle(Words.car3d, line: car)
            if let build = shown.build {
                BuildStatus(build: build, onRetry: onBuild)
            }
            if let files = shown.files {
                Car3dParts(files: files, due: shown.due, history: history)
                    .id(files)
            } else {
                noModel
                Spacer(minLength: 0)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder private var noModel: some View {
        if shown.loading {
            Note(text: Words.car3dLoading, line: nil)
                .padding(.horizontal, OttoSpace.edge)
        } else if shown.build == nil || stopped {
            VStack(alignment: .leading, spacing: OttoSpace.apart) {
                if shown.build == nil {
                    OttoText(shown.damaged ? Words.car3dDamaged : Words.car3dNone, .body)
                        .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                }
                SolidButton(text: Words.car3dPhotograph, action: onPhotograph)
            }
            .padding(.horizontal, OttoSpace.edge)
        }
    }

    private var stopped: Bool {
        guard case .stopped = shown.build else { return false }
        return true
    }
}

private struct BuildStatus: View {
    let build: Car3dShown.Build
    let onRetry: () -> Void

    var body: some View {
        VStack(spacing: OttoSpace.apart) {
            StatusBlock(tone: .plain, icon: nil, word: Car3dWords.title(build), line: Car3dWords.line(build))
            if case .stopped(_, triesAgain: true) = build {
                SolidButton(text: Words.tryAgain, action: onRetry)
            }
        }
        .padding(.horizontal, OttoSpace.edge)
        .padding(.bottom, OttoSpace.apart)
    }
}
