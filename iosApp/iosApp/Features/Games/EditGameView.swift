import SwiftUI
import Shared

/// "Edit game" (spec 008 AC-1 to AC-6): the Create game form, filled in with the Game's nickname and date.
/// Shown as a sheet in its own `NavigationStack`, like Create game.
struct EditGameView: View {
    @State private var model: EditGameModel
    let onClose: () -> Void

    init(gameId: String, onClose: @escaping () -> Void) {
        _model = State(initialValue: EditGameModel(gameId: gameId))
        self.onClose = onClose
    }

    var body: some View {
        CreateGameContent(state: model.state, send: model.send, mode: .edit)
            .task { await model.observeState() }
            .task { await model.observeEffects(onConfirmed: onClose, onClose: onClose) }
    }
}
