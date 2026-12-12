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

    deinit {
        store.clear()
    }
}
