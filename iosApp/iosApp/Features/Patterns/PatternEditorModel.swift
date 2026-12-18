import Observation
import Shared

/// Owns the shared `PatternEditorViewModel`, mirrors its state, and forwards events.
@MainActor
@Observable
final class PatternEditorModel {
    private(set) var state: PatternEditorUiState

    @ObservationIgnored private let store = PatternsViewModelStore()
    @ObservationIgnored private let viewModel: PatternEditorViewModel

    /// - Parameter patternId: the custom Pattern to edit, or nil for a new one.
    /// - Parameter lucky: a new lucky Pattern (spec 014 AC-30a); a saved one keeps its own kind.
    init(patternId: String?, lucky: Bool = false) {
        let names = BingleText.builtInPatternNames
        viewModel = if patternId == nil && lucky {
            store.luckyPatternEditor(builtInNames: names)
        } else {
            store.editor(patternId: patternId, builtInNames: names)
        }
        state = viewModel.uiState.value
    }

    func observeState() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    func observeEffects(onSaved: (String) -> Void, onClose: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .saved(let saved):
                onSaved(saved.patternId)
            case .closed:
                onClose()
            }
        }
    }

    func send(_ event: PatternEditorEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
