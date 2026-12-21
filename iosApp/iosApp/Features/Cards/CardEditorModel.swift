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
    /// - Parameter lucky: a new lucky Card (spec 014 AC-6). An edited Card keeps its kind. The regular built-ins' names are
    ///   this app's strings, so a lucky Card of a built-in's shape names its Pattern in the shown language (AC-12).
    init(gameId: String, cardId: String?, lucky: Bool = false) {
        let names = BingleText.builtInPatternNames
        viewModel = if let cardId {
            store.cardEditor(gameId: gameId, cardId: cardId, regularPatternNames: names)
        } else if lucky {
            store.luckyCardEditor(gameId: gameId, regularPatternNames: names)
        } else {
            store.cardEditor(gameId: gameId, cardId: nil)
        }
        state = viewModel.uiState.value
    }

    /// Card `key` of an import (spec 006 AC-28): "Done" writes into the import's `session`, never to the Game.
    init(gameId: String, session: ImportSession, key: Int32) {
        viewModel = store.importCardEditor(gameId: gameId, session: session, key: key, regularPatternNames: BingleText.builtInPatternNames)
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
