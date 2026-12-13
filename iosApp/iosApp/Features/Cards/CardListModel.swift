import Observation
import Shared

/// Owns the shared `CardListViewModel` for one Game and mirrors its state.
@MainActor
@Observable
final class CardListModel {
    private(set) var state: CardListUiState

    @ObservationIgnored private let store = CardsViewModelStore()
    @ObservationIgnored private let viewModel: CardListViewModel

    init(gameId: String) {
        viewModel = store.cardList(gameId: gameId)
        state = viewModel.uiState.value
    }

    func observe() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    deinit {
        store.clear()
    }
}
