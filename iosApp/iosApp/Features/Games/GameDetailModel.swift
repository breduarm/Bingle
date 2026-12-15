import Observation
import Shared

/// Owns the shared `GameDetailViewModel` for one Game and mirrors its state.
@MainActor
@Observable
final class GameDetailModel {
    private(set) var state: GameDetailUiState

    @ObservationIgnored private let store = GamesViewModelStore()
    @ObservationIgnored private let viewModel: GameDetailViewModel

    init(gameId: String) {
        viewModel = store.gameDetail(gameId: gameId)
        state = viewModel.uiState.value
    }

    func observe() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// Spec 009 AC-7: the Game is deleted.
    func observeEffects(onDeleted: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .deleted:
                onDeleted()
            }
        }
    }

    func send(_ event: GameDetailEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
