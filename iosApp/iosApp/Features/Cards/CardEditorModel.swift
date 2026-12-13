import Observation
import Shared

/// Owns the shared `CardEditorViewModel`, mirrors its state, and forwards events.
@MainActor
@Observable
final class CardEditorModel {
    private(set) var state: CardEditorUiState
    /// Counts label changes the ViewModel refused (over the limit), so the field can show its label again.
    private(set) var labelResets = 0

    @ObservationIgnored private let store = CardsViewModelStore()
    @ObservationIgnored private let viewModel: CardEditorViewModel

    /// - Parameter cardId: the Card or Draft to edit, or nil for a new Card.
    init(gameId: String, cardId: String?) {
        viewModel = store.cardEditor(gameId: gameId, cardId: cardId)
        state = viewModel.uiState.value
    }

    func observeState() async {
        for await state in viewModel.uiState {
            self.state = state
        }
    }

    func observeEffects(onClose: () -> Void) async {
        for await effect in viewModel.effects {
            switch onEnum(of: effect) {
            case .close:
                onClose()
            }
        }
    }

    func send(_ event: CardEditorEvent) {
        viewModel.onEvent(event: event)
        // A refused change emits no new state, and a TextField would keep showing the refused text (AC-15).
        if let change = event as? CardEditorEventLabelChanged, viewModel.uiState.value.label != change.label {
            labelResets += 1
        }
    }

    deinit {
        store.clear()
    }
}
