import Observation
import Shared

/// Owns the shared `PlayViewModel` for one Game, mirrors its state, and forwards events.
@MainActor
@Observable
final class PlayModel {
    private(set) var state: PlayUiState

    @ObservationIgnored private let store = PlayViewModelStore()
    @ObservationIgnored private let viewModel: PlayViewModel

    init(gameId: String) {
        viewModel = store.play(gameId: gameId)
        state = viewModel.uiState.value
    }

    func observe() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// Calls `onFinished` once the Game is finished (spec 004 AC-4).
    func observeEffects(onFinished: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .finished:
                onFinished()
            }
        }
    }

    func send(_ event: PlayEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
