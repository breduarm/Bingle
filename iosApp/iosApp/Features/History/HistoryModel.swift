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

    /// Spec 009 AC-17: a swipe delete failed.
    func observeEffects(onDeleteFailed: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .deleteFailed:
                onDeleteFailed()
            }
        }
    }

    func send(_ event: HistoryEvent) {
        viewModel.onEvent(event: event)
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

    /// Spec 009 AC-8: the Game is deleted.
    func observeEffects(onDeleted: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .deleted:
                onDeleted()
            }
        }
    }

    func send(_ event: FinishedGameEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
