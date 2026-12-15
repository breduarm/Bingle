import Observation
import Shared

/// Owns the shared `CreateGameViewModel`, mirrors its state, and forwards events.
@MainActor
@Observable
final class CreateGameModel {
    private(set) var state: CreateGameUiState

    @ObservationIgnored private let store = GamesViewModelStore()
    @ObservationIgnored private let viewModel: CreateGameViewModel

    init() {
        viewModel = store.createGame()
        state = viewModel.uiState.value
    }

    func observeState() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// Calls the matching closure for each one-off effect.
    func observeEffects(onCreated: (String) -> Void, onClose: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .navigateToDetail(let navigate):
                onCreated(navigate.gameId)
            case .close:
                onClose()
            case .confirmed:
                break // Edit game only
            }
        }
    }

    func send(_ event: CreateGameEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
