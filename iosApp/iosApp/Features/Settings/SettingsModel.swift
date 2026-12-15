import Observation
import Shared

/// Owns the shared `DeleteAllGamesViewModel` for Settings' "Data" section and mirrors its state (spec 009).
@MainActor
@Observable
final class SettingsModel {
    private(set) var state: DeleteAllGamesUiState

    @ObservationIgnored private let store = GamesViewModelStore()
    @ObservationIgnored private let viewModel: DeleteAllGamesViewModel

    init() {
        viewModel = store.deleteAllGames()
        state = viewModel.uiState.value
    }

    func observe() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// Spec 009 AC-15: every Game is gone.
    func observeEffects(onAllDeleted: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .allDeleted:
                onAllDeleted()
            }
        }
    }

    func send(_ event: DeleteAllGamesEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
