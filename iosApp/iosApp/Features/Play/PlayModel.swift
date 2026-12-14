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

    func send(_ event: PlayEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
