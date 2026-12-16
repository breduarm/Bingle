import Observation
import Shared

/// Owns the shared `GamePatternsViewModel` (spec 012): setup step 3 when `openPickerAtStart`, Game detail's
/// Patterns section otherwise. Mirrors its state and forwards events.
@MainActor
@Observable
final class GamePatternsModel {
    private(set) var state: GamePatternsUiState

    @ObservationIgnored private let store = PlayViewModelStore()
    @ObservationIgnored private let viewModel: GamePatternsViewModel

    init(gameId: String, openPickerAtStart: Bool) {
        viewModel = store.gamePatterns(gameId: gameId, openPickerAtStart: openPickerAtStart)
        state = viewModel.uiState.value
    }

    func observe() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// `onConfirmed`: the selection is saved (spec 012 AC-11, AC-20).
    func observeEffects(onConfirmed: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .confirmed:
                onConfirmed()
            }
        }
    }

    func send(_ event: GamePatternsEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
