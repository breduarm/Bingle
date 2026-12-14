import Observation
import Shared

/// Owns the shared `PlayEntryViewModel` that drives Game detail's Play entry point.
@MainActor
@Observable
final class PlayEntryModel {
    private(set) var state: PlayEntryUiState

    @ObservationIgnored private let store = PlayViewModelStore()
    @ObservationIgnored private let viewModel: PlayEntryViewModel

    init(gameId: String) {
        viewModel = store.playEntry(gameId: gameId)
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
