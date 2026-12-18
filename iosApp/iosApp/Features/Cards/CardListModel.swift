import Observation
import Shared

/// Owns the shared `CardListViewModel` for one Game's regular or lucky Cards and mirrors its state.
@MainActor
@Observable
final class CardListModel {
    private(set) var state: CardListUiState

    @ObservationIgnored private let store = CardsViewModelStore()
    @ObservationIgnored private let viewModel: CardListViewModel

    /// - Parameter lucky: the Game's lucky Cards (spec 014 AC-3, AC-25) rather than its regular ones.
    init(gameId: String, lucky: Bool = false) {
        viewModel = lucky ? store.luckyCardList(gameId: gameId) : store.cardList(gameId: gameId)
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
