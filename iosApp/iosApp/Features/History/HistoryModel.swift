import Observation
import Shared

/// Owns the shared `HistoryViewModel` and mirrors its state for SwiftUI.
@MainActor
@Observable
final class HistoryModel {
    private(set) var state: HistoryUiState

    @ObservationIgnored private let store = HistoryViewModelStore()
    @ObservationIgnored private let viewModel: HistoryViewModel

    init() {
        viewModel = store.history()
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

/// Owns the shared `FinishedGameViewModel` for one Game and mirrors its state for SwiftUI.
@MainActor
@Observable
final class FinishedGameModel {
    private(set) var state: FinishedGameUiState

    @ObservationIgnored private let store = HistoryViewModelStore()
    @ObservationIgnored private let viewModel: FinishedGameViewModel

    init(gameId: String) {
        viewModel = store.finishedGame(gameId: gameId)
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
