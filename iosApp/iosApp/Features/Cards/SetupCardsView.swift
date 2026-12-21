import SwiftUI
import Shared

/// Setup step 2 (spec 012 AC-6 to AC-8): add Cards, then "Next"; with no Card yet, "Skip for now".
/// Back returns to step 1. With `lucky`, setup step 3, the lucky Cards (spec 014 AC-1 to AC-5); back returns to step 2.
struct SetupCardsView: View {
    @State private var cards: CardListModel
    /// The Card editor being shown, if any. A full-screen cover, so no swipe can skip the leave prompt.
    @State private var editing: SetupCardEditorTarget?
    /// Set to start an import (spec 006).
    @State private var importSource: ImportSource?
    private let gameId: String
    private let lucky: Bool
    private let onNext: () -> Void

    init(gameId: String, lucky: Bool = false, onNext: @escaping () -> Void) {
        self.gameId = gameId
        self.lucky = lucky
        self.onNext = onNext
        _cards = State(initialValue: CardListModel(gameId: gameId, lucky: lucky))
    }

    var body: some View {
        SetupCardsContent(
            cards: cards.state,
            lucky: lucky,
            onAddCard: { openEditor(cardId: nil) },
            onImport: { importSource = $0 },
            onOpenCard: { openEditor(cardId: $0) },
            onNext: onNext
        )
        .task { await cards.observe() }
        // Spec 006: an import finds each Card's kind itself, from either step.
        .cardImport(gameId: gameId, source: $importSource)
        // Back from the editor lands on step 2 (AC-6).
        .fullScreenCover(item: $editing) { target in
            // A Card added here is a lucky Card (spec 014 AC-8).
            CardEditorView(gameId: gameId, cardId: target.cardId, lucky: lucky, onClose: { editing = nil })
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
    var lucky = false
    let onAddCard: () -> Void
    /// "Add card" offers importing too (spec 006 AC-1).
    var onImport: ((ImportSource) -> Void)?
    let onOpenCard: (String) -> Void
    let onNext: () -> Void

    var body: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 12) {
                    SetupStepIndicator(step: lucky ? .luckyCards : .cards)
                    Text(lucky ? "setup_lucky_title" : "setup_cards_title").font(.headline)
                    Text(lucky ? "setup_lucky_body" : "setup_cards_body")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
            .listRowBackground(Color.clear)
            CardListSection(state: cards, lucky: lucky, onImport: onImport, onAddCard: onAddCard, onOpenCard: onOpenCard)
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            // "Add card" is the step's main action (UX notes), as on Game detail.
            ToolbarItem(placement: .primaryAction) {
                if let onImport {
                    AddCardMenu(onManual: onAddCard, onImport: onImport) { Text(lucky ? "action_add_lucky_card" : "action_add_card") }
                } else {
                    Button(lucky ? "action_add_lucky_card" : "action_add_card", action: onAddCard)
                }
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

#Preview("No lucky cards") {
    NavigationStack {
        SetupCardsContent(cards: CardListUiStateEmpty.shared, lucky: true, onAddCard: {}, onOpenCard: { _ in }, onNext: {})
    }
}

#Preview("Lucky cards") {
    NavigationStack {
        SetupCardsContent(
            cards: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: true,
                        shape: Set([2, 7, 10, 11, 13, 14, 17, 22].map { KotlinInt(int: $0) })),
            ]),
            lucky: true,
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
