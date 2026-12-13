import SwiftUI
import Shared

struct GameDetailView: View {
    @State private var model: GameDetailModel
    @State private var cards: CardListModel
    /// The Card editor being shown, if any. A full-screen cover, so no swipe can skip the leave prompt.
    @State private var editing: EditorTarget?
    private let gameId: String

    init(gameId: String) {
        self.gameId = gameId
        _model = State(initialValue: GameDetailModel(gameId: gameId))
        _cards = State(initialValue: CardListModel(gameId: gameId))
    }

    var body: some View {
        GameDetailContent(
            state: model.state,
            cards: cards.state,
            // Straight to a blank editor until spec 006 adds the import chooser (spec 002 AC-3).
            onAddCard: { openEditor(cardId: nil) },
            onOpenCard: { cardId in openEditor(cardId: cardId) }
        )
        .task { await model.observe() }
        .task { await cards.observe() }
        .fullScreenCover(item: $editing) { target in
            CardEditorView(gameId: gameId, cardId: target.cardId, onClose: { editing = nil })
        }
    }

    private func openEditor(cardId: String?) {
        // Ignore a second tap while the editor is already opening.
        guard editing == nil else { return }
        editing = EditorTarget(cardId: cardId)
    }
}

private struct EditorTarget: Identifiable {
    let id = UUID()
    /// Nil for a new Card.
    let cardId: String?
}

/// The Game header from `feature/games` and the cards section from `feature/cards`, composed here, so
/// the features never depend on each other. No "Play" until spec 003.
struct GameDetailContent: View {
    let state: GameDetailUiState
    let cards: CardListUiState
    let onAddCard: () -> Void
    let onOpenCard: (String) -> Void

    var body: some View {
        content
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                // Offered for every Game, with or without Cards (spec 002 AC-1, AC-2).
                if case .content = onEnum(of: state) {
                    ToolbarItem(placement: .primaryAction) {
                        Button("action_add_card", action: onAddCard)
                    }
                }
            }
    }

    @ViewBuilder
    private var content: some View {
        switch onEnum(of: state) {
        case .loading:
            Color.clear
        case .notFound:
            ContentUnavailableView("detail_not_found", systemImage: "questionmark.folder")
        case .error:
            ContentUnavailableView("detail_error", systemImage: "exclamationmark.triangle")
        case .content(let game):
            List {
                Section {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(game.nickname)
                            .font(.title2.bold())
                            .accessibilityAddTraits(.isHeader)
                        Text(game.date.formattedMedium)
                            .foregroundStyle(.secondary)
                    }
                }
                CardListSection(state: cards, onAddCard: onAddCard, onOpenCard: onOpenCard)
            }
        }
    }
}

#Preview("Content") {
    NavigationStack {
        GameDetailContent(
            state: GameDetailUiStateContent(nickname: "Friday at St. Mary's", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12)),
            cards: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: false),
                CardRow(id: "b", label: nil, number: 2, isDraft: true, isLuckyNumbers: false),
            ]),
            onAddCard: {},
            onOpenCard: { _ in }
        )
    }
}

#Preview("No cards") {
    NavigationStack {
        GameDetailContent(
            state: GameDetailUiStateContent(nickname: "Friday at St. Mary's", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12)),
            cards: CardListUiStateEmpty.shared,
            onAddCard: {},
            onOpenCard: { _ in }
        )
    }
}

#Preview("Not found") {
    NavigationStack {
        GameDetailContent(state: GameDetailUiStateNotFound.shared, cards: CardListUiStateLoading.shared, onAddCard: {}, onOpenCard: { _ in })
    }
}
