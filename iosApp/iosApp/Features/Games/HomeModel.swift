import Observation
import Shared

/// Owns the shared `HomeViewModel` and mirrors its state for SwiftUI.
@MainActor
@Observable
final class HomeModel {
    private(set) var state: HomeUiState

    @ObservationIgnored private let store = GamesViewModelStore()
    @ObservationIgnored private let viewModel: HomeViewModel

    init() {
        viewModel = store.home()
        state = viewModel.uiState.value
    }

    func observe() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    /// Spec 008 AC-7: the app opened with no active Games. Sent at most once per launch.
    /// Spec 009 AC-17: a swipe delete failed.
    func observeEffects(onOpenCreateGame: () -> Void, onDeleteFailed: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .openCreateGame:
                onOpenCreateGame()
            case .deleteFailed:
                onDeleteFailed()
            }
        }
    }

    func send(_ event: HomeEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        store.clear()
    }
}
