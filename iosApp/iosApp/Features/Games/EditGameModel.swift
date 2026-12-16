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

    /// `onConfirmed`: saved or unchanged. `onClose`: cancelled, or the Game could not be opened.
    /// Edit game closes on both; setup step 1 goes on to step 2 on a confirm (spec 012 AC-9).
    func observeEffects(onConfirmed: () -> Void, onClose: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .confirmed:
                onConfirmed()
            case .close:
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
