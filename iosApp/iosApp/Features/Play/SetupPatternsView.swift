import SwiftUI
import Shared

/// Setup step 4 (spec 012 AC-10 to AC-12, spec 014 AC-15 to AC-17): the Pattern picker as a full screen, with the
/// Game's lucky Patterns already ticked. "Done" saves and goes on to Game detail; back returns to step 3 with nothing saved.
struct SetupPatternsView: View {
    @State private var model: GamePatternsModel
    private let onDone: () -> Void

    init(gameId: String, onDone: @escaping () -> Void) {
        _model = State(initialValue: GamePatternsModel(gameId: gameId, openPickerAtStart: true))
        self.onDone = onDone
    }

    var body: some View {
        SetupPatternsContent(state: model.state, send: model.send)
            .task { await model.observe() }
            .task { await model.observeEffects(onConfirmed: onDone) }
    }
}

/// Stateless and previewable.
struct SetupPatternsContent: View {
    let state: GamePatternsUiState
    let send: (GamePatternsEvent) -> Void

    var body: some View {
        content.navigationBarTitleDisplayMode(.inline)
    }

    @ViewBuilder
    private var content: some View {
        if state.loadFailed {
            ContentUnavailableView("detail_patterns_error", systemImage: "exclamationmark.triangle")
        } else if let picker = state.picker {
            PatternPickerList(
                picker: picker,
                actions: .gamePatterns(send),
                confirmLabel: "action_done", // AC-11
                errorMessage: state.saveFailed ? String(localized: "play_error_save") : nil
            ) {
                Section {
                    SetupStepIndicator(step: .patterns)
                }
                .listRowBackground(Color.clear)
            }
        } else {
            // Before the Game is read (a local read), and after "Done" while Game detail opens: the step stays put.
            List {
                Section { SetupStepIndicator(step: .patterns) }
                    .listRowBackground(Color.clear)
            }
        }
    }
}

#Preview("Picker") {
    NavigationStack {
        SetupPatternsContent(state: previewState(picker: previewPicker), send: { _ in })
    }
}

/// Spec 014 AC-15, AC-16: the Game's lucky Patterns in their own section, already ticked.
#Preview("Lucky numbers") {
    let picker = PatternPickerUi(
        options: previewPicker.options.map {
            PatternOptionUi(id: $0.id, name: $0.name, preview: $0.preview, isSelected: false, isWon: false, isLucky: false)
        },
        canConfirm: true,
        canCreate: true,
        savesOnTap: false,
        needsOneHint: false,
        luckyOptions: [
            PatternOptionUi(id: "lucky_plus", name: PatternNameCustom(text: "+"), preview: previewCells([2, 7, 10, 11, 13, 14, 17, 22]),
                            isSelected: true, isWon: false, isLucky: true),
        ]
    )
    return NavigationStack {
        SetupPatternsContent(state: previewState(picker: picker), send: { _ in })
    }
}

#Preview("Save failed") {
    NavigationStack {
        SetupPatternsContent(state: previewState(picker: previewPicker, saveFailed: true), send: { _ in })
    }
}

#Preview("Load failed") {
    NavigationStack {
        SetupPatternsContent(state: previewState(picker: nil, loadFailed: true), send: { _ in })
    }
}

private let previewPicker = PatternPickerUi(
    options: [
        PatternOptionUi(id: "single_line", name: PatternNameBuiltIn(pattern: .singleLine), preview: previewCells([0, 1, 2, 3, 4]), isSelected: true, isWon: false, isLucky: false),
        PatternOptionUi(id: "four_corners", name: PatternNameBuiltIn(pattern: .fourCorners), preview: previewCells([0, 4, 20, 24]), isSelected: false, isWon: false, isLucky: false),
    ],
    canConfirm: true,
    canCreate: true,
    savesOnTap: false,
    needsOneHint: false,
    luckyOptions: []
)

private func previewState(picker: PatternPickerUi?, loadFailed: Bool = false, saveFailed: Bool = false) -> GamePatternsUiState {
    GamePatternsUiState(isLoading: false, loadFailed: loadFailed, active: [], picker: picker, saveFailed: saveFailed, bingo: nil)
}
