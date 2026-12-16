import Observation
import Shared

/// Owns the shared `PlayViewModel` for one Game, mirrors its state, and forwards events.
@MainActor
@Observable
final class PlayModel {
    private(set) var state: PlayUiState

    @ObservationIgnored private let store = PlayViewModelStore()
    @ObservationIgnored private let viewModel: PlayViewModel
    @ObservationIgnored private var observing: Task<Void, Never>?

    init(gameId: String) {
        viewModel = store.play(gameId: gameId)
        state = viewModel.uiState.value
    }

    /// Mirrors the state for as long as this model lives, not only while Play is on screen: Card detail is pushed over
    /// Play and is drawn from this state (spec 013 AC-10 to AC-15). Calling it again does nothing.
    func startObserving() {
        guard observing == nil else { return }
        observing = Task { [weak self, viewModel] in
            for await state in viewModel.uiState {
                guard let self else { return }
                self.state = state
            }
        }
    }

    /// Calls `onFinished` once the Game is finished (spec 004 AC-4).
    func observeEffects(onFinished: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .finished:
                onFinished()
            }
        }
    }

    func send(_ event: PlayEvent) {
        viewModel.onEvent(event: event)
    }

    deinit {
        observing?.cancel()
        store.clear()
    }
}
