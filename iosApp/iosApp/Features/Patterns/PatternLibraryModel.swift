import Observation
import Shared

/// Owns the shared `PatternLibraryViewModel` and mirrors its state for SwiftUI.
@MainActor
@Observable
final class PatternLibraryModel {
    private(set) var state: PatternLibraryUiState

    @ObservationIgnored private let store = PatternsViewModelStore()
    @ObservationIgnored private let viewModel: PatternLibraryViewModel

    init() {
        viewModel = store.library()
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
