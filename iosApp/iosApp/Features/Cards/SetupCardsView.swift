import SwiftUI
import Shared

/// Setup step 2 (spec 012 AC-6 to AC-8): add Cards, then "Next"; with no Card yet, "Skip for now".
/// Back returns to step 1.
struct SetupCardsView: View {
    @State private var cards: CardListModel
    /// The Card editor being shown, if any. A full-screen cover, so no swipe can skip the leave prompt.
    @State private var editing: SetupCardEditorTarget?
    private let gameId: String
    private let onNext: () -> Void

    init(gameId: String, onNext: @escaping () -> Void) {
        self.gameId = gameId
        self.onNext = onNext
        _cards = State(initialValue: CardListModel(gameId: gameId))
    }

    var body: some View {
        SetupCardsContent(
            cards: cards.state,
            onAddCard: { openEditor(cardId: nil) },
            onOpenCard: { openEditor(cardId: $0) },
            onNext: onNext
        )
        .task { await cards.observe() }
        // Back from the editor lands on step 2 (AC-6).
        .fullScreenCover(item: $editing) { target in
            CardEditorView(gameId: gameId, cardId: target.cardId, onClose: { editing = nil })
        }
    }

    private func openEditor(cardId: String?) {
        // Ignore a second tap while the editor is already opening.
        guard editing == nil else { return }
        editing = SetupCardEditorTarget(cardId: cardId)
    }
}

private struct SetupCardEditorTarget: Identifiable {
    let id = UUID()
    /// Nil for a new Card.
    let cardId: String?
}

/// Stateless and previewable.
struct SetupCardsContent: View {
    let cards: CardListUiState
    let onAddCard: () -> Void
    let onOpenCard: (String) -> Void
    let onNext: () -> Void

    var body: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 12) {
                    SetupStepIndicator(step: .cards)
                    Text("setup_cards_title").font(.headline)
                    Text("setup_cards_body")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
            .listRowBackground(Color.clear)
            CardListSection(state: cards, onAddCard: onAddCard, onOpenCard: onOpenCard)
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            // "Add card" is the step's main action (UX notes), as on Game detail.
            ToolbarItem(placement: .primaryAction) {
                Button("action_add_card", action: onAddCard)
            }
        }
        .safeAreaInset(edge: .bottom) {
            nextButton
                .padding()
                .background(.bar)
        }
    }

    /// AC-7, AC-8: always possible to go on; only with no Card does it say the Cards can come later.
    @ViewBuilder
    private var nextButton: some View {
        if case .empty = onEnum(of: cards) {
            Button(action: onNext) {
                Text("action_skip_for_now").frame(maxWidth: .infinity, minHeight: 48)
            }
            .buttonStyle(.bordered)
            .controlSize(.large)
        } else {
            Button(action: onNext) {
                Text("action_next").frame(maxWidth: .infinity, minHeight: 48)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
        }
    }
}

#Preview("No cards") {
    NavigationStack {
        SetupCardsContent(cards: CardListUiStateEmpty.shared, onAddCard: {}, onOpenCard: { _ in }, onNext: {})
    }
}

#Preview("Cards") {
    NavigationStack {
        SetupCardsContent(
            cards: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: false, shape: []),
                CardRow(id: "b", label: nil, number: 2, isDraft: true, isLuckyNumbers: false, shape: []),
            ]),
            onAddCard: {},
            onOpenCard: { _ in },
            onNext: {}
        )
    }
}

#Preview("Error") {
    NavigationStack {
        SetupCardsContent(cards: CardListUiStateError.shared, onAddCard: {}, onOpenCard: { _ in }, onNext: {})
    }
}
