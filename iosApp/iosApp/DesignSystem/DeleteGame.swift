import SwiftUI
import Shared

/// The "…" menu of Game detail and the Finished game view, holding "Delete game" (spec 009 AC-1, AC-2). It's in a
/// menu, not a visible button, so it can't be tapped by accident.
struct GameOverflowMenu: View {
    let isDisabled: Bool
    let onDeleteGame: () -> Void

    var body: some View {
        Menu {
            Button("action_delete_game", role: .destructive, action: onDeleteGame)
        } label: {
            Label("action_more_options", systemImage: "ellipsis.circle")
        }
        .disabled(isDisabled)
    }
}

/// What the delete prompt says (spec 009 AC-5): the Game, and what goes with it.
struct DeleteGamePrompt {
    let nickname: String
    let date: Kotlinx_datetimeLocalDate
    /// `Int32`, so the `%d` plural keys match (a Swift `Int` would look up `%lld`).
    let cardCount: Int32
    let callCount: Int32

    var message: String {
        let day = date.formattedMedium
        let cards = String(localized: "game_delete_card_count \(cardCount)")
        let calls = String(localized: "game_delete_call_count \(callCount)")
        let what: String? = switch (cardCount > 0, callCount > 0) {
        case (true, true): String(localized: "game_delete_counts_both \(cards) \(calls)")
        case (true, false): cards
        case (false, true): calls
        case (false, false): nil
        }
        if let what {
            return String(localized: "game_delete_body \(nickname) \(day) \(what)")
        }
        return String(localized: "game_delete_body_empty \(nickname) \(day)")
    }
}

/// The delete prompt and the delete error (spec 009 AC-5, AC-6, AC-17). Read-only bindings: each alert closes only
/// through its buttons, and each button sends its own event.
struct DeleteGameAlerts: ViewModifier {
    let prompt: DeleteGamePrompt?
    let isPromptShown: Bool
    let failed: Bool
    let onConfirm: () -> Void
    let onDismiss: () -> Void
    let onErrorShown: () -> Void

    func body(content: Content) -> some View {
        content
            .alert("game_delete_title", isPresented: Binding(get: { isPromptShown && !failed }, set: { _ in })) {
                Button("action_delete", role: .destructive, action: onConfirm)
                Button("action_cancel", role: .cancel, action: onDismiss)
            } message: {
                Text(prompt?.message ?? "")
            }
            .alert("game_delete_error_title", isPresented: Binding(get: { failed }, set: { _ in })) {
                Button("action_ok", role: .cancel, action: onErrorShown)
            } message: {
                Text("game_delete_error_body")
            }
    }
}
