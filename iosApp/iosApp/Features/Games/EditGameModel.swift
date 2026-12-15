import Observation
import Shared

/// Owns the shared `EditGameViewModel` (spec 008), mirrors its state, and forwards events.
@MainActor
@Observable
final class EditGameModel {
    private(set) var state: CreateGameUiState

    @ObservationIgnored private let store = GamesViewModelStore()
    @ObservationIgnored private let viewModel: EditGameViewModel

    init(gameId: String) {
        viewModel = store.editGame(gameId: gameId)
        state = viewModel.uiState.value
    }

    func observeState() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// Every effect of "Edit game" closes it: saved, cancelled, unchanged, or the Game could not be opened.
    func observeEffects(onClose: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .confirmed, .close:
                onClose()
            case .navigateToDetail:
                break // never sent when editing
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
