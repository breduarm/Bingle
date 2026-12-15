import SwiftUI
import Shared

struct GameDetailView: View {
    @State private var model: GameDetailModel
    @State private var cards: CardListModel
    @State private var playEntry: PlayEntryModel
    /// The Card editor being shown, if any. A full-screen cover, so no swipe can skip the leave prompt.
    @State private var editing: EditorTarget?
    /// "Edit game" is shown (spec 008 AC-1), as a sheet like Create game.
    @State private var isEditingGame = false
    private let gameId: String
    private let onPlay: () -> Void
    private let onFinished: () -> Void
    private let onDeleted: () -> Void

    /// `onFinished`: the Game is finished, so it must not show here (spec 004 AC-7).
    /// `onDeleted`: the Game is deleted, so go back to Home (spec 009 AC-7).
    init(gameId: String, onPlay: @escaping () -> Void, onFinished: @escaping () -> Void, onDeleted: @escaping () -> Void) {
        self.gameId = gameId
        self.onPlay = onPlay
        self.onFinished = onFinished
        self.onDeleted = onDeleted
        _playEntry = State(initialValue: PlayEntryModel(gameId: gameId))
        _model = State(initialValue: GameDetailModel(gameId: gameId))
        _cards = State(initialValue: CardListModel(gameId: gameId))
    }

    var body: some View {
        GameDetailContent(
            state: model.state,
            cards: cards.state,
            playEntry: playEntry.state,
            // Straight to a blank editor until spec 006 adds the import chooser (spec 002 AC-3).
            onAddCard: { openEditor(cardId: nil) },
            onOpenCard: { cardId in openEditor(cardId: cardId) },
            // Nothing else opens while the Game is being deleted (spec 009).
            onPlay: { if !isDeleting { onPlay() } },
            onEditGame: { isEditingGame = true },
            onDeleteGame: { model.send(GameDetailEventDeleteTapped.shared) }
        )
        .modifier(deleteAlerts)
        .task { await model.observe() }
        .task { await model.observeEffects(onDeleted: onDeleted) }
        .task { await cards.observe() }
        .task { await playEntry.observe() }
        .onChange(of: isFinished, initial: true) { _, finished in
            if finished { onFinished() }
        }
        .sheet(isPresented: $isEditingGame) {
            NavigationStack {
                EditGameView(gameId: gameId, onClose: { isEditingGame = false })
            }
        }
        .fullScreenCover(item: $editing) { target in
            CardEditorView(gameId: gameId, cardId: target.cardId, onClose: { editing = nil })
        }
    }

    private var deleteAlerts: DeleteGameAlerts {
        let game: GameDetailUiStateContent? = if case .content(let game) = onEnum(of: model.state) { game } else { nil }
        return DeleteGameAlerts(
            prompt: game.map {
                DeleteGamePrompt(nickname: $0.nickname, date: $0.date, cardCount: $0.cardCount, callCount: $0.callCount)
            },
            isPromptShown: game?.isDeletePromptShown ?? false,
            failed: game?.deleteFailed ?? false,
            onConfirm: { model.send(GameDetailEventDeleteConfirmed.shared) },
            onDismiss: { model.send(GameDetailEventDeleteDismissed.shared) },
            onErrorShown: { model.send(GameDetailEventDeleteErrorShown.shared) }
        )
    }

    private var isFinished: Bool {
        if case .finished = onEnum(of: model.state) { true } else { false }
    }

    private var isDeleting: Bool {
        if case .content(let game) = onEnum(of: model.state) { game.isDeleting } else { false }
    }

    private func openEditor(cardId: String?) {
        // Ignore a second tap while the editor is already opening, or while the Game is being deleted.
        guard editing == nil, !isDeleting else { return }
        editing = EditorTarget(cardId: cardId)
    }
}

private struct EditorTarget: Identifiable {
    let id = UUID()
    /// Nil for a new Card.
    let cardId: String?
}

/// The Game header from `feature/games`, the Play entry point from `feature/play` and the cards section
/// from `feature/cards`, composed here, so the features never depend on each other.
struct GameDetailContent: View {
    let state: GameDetailUiState
    let cards: CardListUiState
    let playEntry: PlayEntryUiState
    let onAddCard: () -> Void
    let onOpenCard: (String) -> Void
    let onPlay: () -> Void
    let onEditGame: () -> Void
    let onDeleteGame: () -> Void

    var body: some View {
        content
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                // Offered for every Game, with or without Cards (spec 002 AC-1, AC-2).
                if case .content(let game) = onEnum(of: state) {
                    // Spec 008 AC-1: the nickname and date can be fixed.
                    ToolbarItem(placement: .topBarTrailing) {
                        Button("action_edit_game", action: onEditGame).disabled(game.isDeleting)
                    }
                    // Spec 009 AC-1.
                    ToolbarItem(placement: .topBarTrailing) {
                        GameOverflowMenu(isDisabled: game.isDeleting, onDeleteGame: onDeleteGame)
                    }
                    ToolbarItem(placement: .primaryAction) {
                        Button("action_add_card", action: onAddCard)
                    }
                }
            }
    }

    @ViewBuilder
    private var content: some View {
        switch onEnum(of: state) {
        case .loading, .finished:
            // A finished Game never shows here (spec 004 AC-7); the view leaves at once.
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
                    PlayEntryRow(state: playEntry, onPlay: onPlay)
                }
                CardListSection(state: cards, onAddCard: onAddCard, onOpenCard: onOpenCard)
            }
        }
    }
}

/// Play, or Resume with the number of Calls; disabled with a reason until a Card is complete (spec 003 AC-1 to AC-3).
private struct PlayEntryRow: View {
    let state: PlayEntryUiState
    let onPlay: () -> Void

    var body: some View {
        switch onEnum(of: state) {
        // Nothing while loading, once finished, or when the play state can't be read; the cards section still works.
        case .loading, .hidden, .error:
            EmptyView()
        case .disabled:
            VStack(alignment: .leading, spacing: 8) {
                playButton(title: "action_play").disabled(true)
                Text("detail_play_disabled")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        case .enabled(let enabled):
            VStack(alignment: .leading, spacing: 8) {
                playButton(title: enabled.callCount == 0 ? "action_play" : "action_resume")
                if enabled.callCount > 0 {
                    Text("detail_play_calls \(enabled.callCount)")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
        }
    }

    private func playButton(title: LocalizedStringKey) -> some View {
        Button(action: onPlay) {
            Text(title).font(.headline).frame(maxWidth: .infinity, minHeight: 48)
        }
        .buttonStyle(.borderedProminent)
        .controlSize(.large)
    }
}

#Preview("Content") {
    NavigationStack {
        GameDetailContent(
            state: GameDetailUiStateContent(
                nickname: "Friday at St. Mary's",
                date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12),
                cardCount: 2,
                callCount: 12,
                isDeletePromptShown: false,
                isDeleting: false,
                deleteFailed: false
            ),
            cards: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: false),
                CardRow(id: "b", label: nil, number: 2, isDraft: true, isLuckyNumbers: false),
            ]),
            playEntry: PlayEntryUiStateEnabled(callCount: 12),
            onAddCard: {},
            onOpenCard: { _ in },
            onPlay: {},
            onEditGame: {},
            onDeleteGame: {}
        )
    }
}

#Preview("No cards") {
    NavigationStack {
        GameDetailContent(
            state: GameDetailUiStateContent(
                nickname: "Friday at St. Mary's",
                date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12),
                cardCount: 0,
                callCount: 0,
                isDeletePromptShown: false,
                isDeleting: false,
                deleteFailed: false
            ),
            cards: CardListUiStateEmpty.shared,
            playEntry: PlayEntryUiStateDisabled.shared,
            onAddCard: {},
            onOpenCard: { _ in },
            onPlay: {},
            onEditGame: {},
            onDeleteGame: {}
        )
    }
}

#Preview("Not found") {
    NavigationStack {
        GameDetailContent(state: GameDetailUiStateNotFound.shared, cards: CardListUiStateLoading.shared, playEntry: PlayEntryUiStateLoading.shared, onAddCard: {}, onOpenCard: { _ in }, onPlay: {}, onEditGame: {}, onDeleteGame: {})
    }
}
