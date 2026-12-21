import SwiftUI
import Shared

struct GameDetailView: View {
    @State private var model: GameDetailModel
    @State private var cards: CardListModel
    @State private var luckyCards: CardListModel
    @State private var playEntry: PlayEntryModel
    @State private var patterns: GamePatternsModel
    /// Shown only once the picker sheet is gone: SwiftUI can drop a cover presented in the same update that
    /// dismisses a sheet, as when a change completes a Pattern (plan R1).
    @State private var isBingoPresented = false
    /// True from the sheet's show until its `onDismiss`, so the Bingo! cover waits for the sheet to be gone,
    /// not just for the picker state to clear.
    @State private var isPickerShown = false
    /// The Card editor being shown, if any. A full-screen cover, so no swipe can skip the leave prompt.
    @State private var editing: EditorTarget?
    /// "Edit game" is shown (spec 008 AC-1), as a sheet like Create game.
    @State private var isEditingGame = false
    /// Set to start an import (spec 006).
    @State private var importSource: ImportSource?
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
        _luckyCards = State(initialValue: CardListModel(gameId: gameId, lucky: true))
        _patterns = State(initialValue: GamePatternsModel(gameId: gameId, openPickerAtStart: false))
    }

    var body: some View {
        GameDetailContent(
            state: model.state,
            cards: cards.state,
            luckyCards: luckyCards.state,
            playEntry: playEntry.state,
            patterns: patterns.state,
            // "Enter manually" (spec 006 AC-1).
            onAddCard: { openEditor(cardId: nil) },
            // Spec 014 AC-25: a Card added here is a lucky Card (AC-8).
            onAddLuckyCard: { openEditor(cardId: nil, lucky: true) },
            // Spec 006: not while the Game is being deleted.
            onImport: { if !isDeleting { importSource = $0 } },
            onOpenCard: { cardId in openEditor(cardId: cardId) },
            // Nothing else opens while the Game is being deleted (spec 009).
            onPlay: { if !isDeleting { onPlay() } },
            onEditGame: { isEditingGame = true },
            onDeleteGame: { model.send(GameDetailEventDeleteTapped.shared) },
            // AC-20: "Change" opens the picker over Game detail. Not while the Game is being deleted.
            onChangePatterns: { if !isDeleting { patterns.send(GamePatternsEventOpenPicker.shared) } }
        )
        .modifier(deleteAlerts)
        .cardImport(gameId: gameId, source: $importSource)
        .task { await model.observe() }
        .task { await model.observeEffects(onDeleted: onDeleted) }
        .task { await cards.observe() }
        .task { await luckyCards.observe() }
        .task { await playEntry.observe() }
        .task { await patterns.observe() }
        .onChange(of: isFinished, initial: true) { _, finished in
            if finished { onFinished() }
        }
        .sheet(isPresented: $isEditingGame) {
            NavigationStack {
                EditGameView(gameId: gameId, onClose: { isEditingGame = false })
            }
        }
        .fullScreenCover(item: $editing) { target in
            CardEditorView(gameId: gameId, cardId: target.cardId, lucky: target.lucky, onClose: { editing = nil })
        }
        // Each tap is saved at once; Close or a swipe only hides the sheet (spec 013 AC-1, AC-2). A save error belongs to
        // this opening. A win a tap makes is shown from inside the sheet (spec 013 AC-4).
        .sheet(
            isPresented: Binding(get: { patterns.state.picker != nil }, set: { if !$0 { dismissPicker() } }),
            onDismiss: {
                isPickerShown = false
                syncBingo()
            }
        ) {
            if let picker = patterns.state.picker {
                PatternPickerView(
                    picker: picker,
                    actions: .gamePatterns(patterns.send),
                    onDismiss: dismissPicker,
                    errorMessage: patterns.state.saveFailed ? String(localized: "play_error_save") : nil,
                    bingo: patterns.state.bingo,
                    onDismissBingo: { patterns.send(GamePatternsEventDismissBingo.shared) }
                )
                .onAppear { isPickerShown = true }
            }
        }
        // Plan R1: a change that completes a Pattern is announced here, at once, and only here.
        .fullScreenCover(isPresented: $isBingoPresented) {
            if let bingo = patterns.state.bingo {
                BingoView(bingo: bingo, onDismiss: { patterns.send(GamePatternsEventDismissBingo.shared) })
            }
        }
        .onChange(of: patterns.state.bingo != nil) { syncBingo() }
    }

    private func dismissPicker() {
        patterns.send(GamePatternsEventDismissPicker.shared)
        patterns.send(GamePatternsEventSaveErrorShown.shared)
    }

    private func syncBingo() {
        if patterns.state.bingo == nil {
            isBingoPresented = false
        } else if patterns.state.picker == nil && !isPickerShown {
            isBingoPresented = true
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

    private func openEditor(cardId: String?, lucky: Bool = false) {
        // Ignore a second tap while the editor is already opening, or while the Game is being deleted.
        guard editing == nil, !isDeleting else { return }
        editing = EditorTarget(cardId: cardId, lucky: lucky)
    }
}

private struct EditorTarget: Identifiable {
    let id = UUID()
    /// Nil for a new Card.
    let cardId: String?
    /// A new lucky Card. An opened Card keeps its own kind.
    let lucky: Bool
}

/// The Game header from `feature/games`, the Play entry point from `feature/play` and the cards section
/// from `feature/cards`, composed here, so the features never depend on each other.
struct GameDetailContent: View {
    let state: GameDetailUiState
    let cards: CardListUiState
    let luckyCards: CardListUiState
    let playEntry: PlayEntryUiState
    let patterns: GamePatternsUiState
    let onAddCard: () -> Void
    let onAddLuckyCard: () -> Void
    /// "Add card" offers importing too (spec 006 AC-1).
    var onImport: ((ImportSource) -> Void)?
    let onOpenCard: (String) -> Void
    let onPlay: () -> Void
    let onEditGame: () -> Void
    let onDeleteGame: () -> Void
    let onChangePatterns: () -> Void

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
                        if let onImport {
                            AddCardMenu(onManual: onAddCard, onImport: onImport) { Text("action_add_card") }
                                .disabled(game.isDeleting)
                        } else {
                            Button("action_add_card", action: onAddCard)
                        }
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
                }
                // Spec 014 AC-25: the active Patterns, the Cards, then the lucky Cards.
                PatternsSection(state: patterns, isDisabled: game.isDeleting, onChange: onChangePatterns)
                CardListSection(state: cards, onImport: onImport, onAddCard: onAddCard, onOpenCard: onOpenCard)
                CardListSection(state: luckyCards, lucky: true, showsAddInHeader: true, onImport: onImport, onAddCard: onAddLuckyCard, onOpenCard: onOpenCard)
            }
            // AC-19: Start playing / Resume is the primary action, always in reach.
            .safeAreaInset(edge: .bottom) {
                PlayEntryBar(state: playEntry, onPlay: onPlay)
            }
        }
    }
}

/// The Game's active Patterns, with "Change" (spec 012 AC-18, AC-20).
private struct PatternsSection: View {
    let state: GamePatternsUiState
    let isDisabled: Bool
    let onChange: () -> Void

    var body: some View {
        Section {
            if state.loadFailed {
                Text("detail_patterns_error")
            } else {
                ForEach(state.activeRegular, id: \.id) { pattern in
                    ActivePatternRow(pattern: pattern)
                }
                // Spec 014 AC-25: the selected lucky Patterns as their own group.
                if !state.activeLucky.isEmpty {
                    Text("card_tag_lucky")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .accessibilityAddTraits(.isHeader)
                    ForEach(state.activeLucky, id: \.id) { pattern in
                        ActivePatternRow(pattern: pattern)
                    }
                }
            }
        } header: {
            HStack {
                Text("detail_patterns_title")
                Spacer()
                Button("action_change", action: onChange)
                    .font(.subheadline.weight(.semibold))
                    .textCase(nil)
                    .disabled(isDisabled || state.isLoading || state.loadFailed)
            }
        }
    }
}

private struct ActivePatternRow: View {
    let pattern: ActivePatternUi

    var body: some View {
        HStack(spacing: 16) {
            PatternPreview(cells: Set(pattern.preview.map { $0.int32Value }))
                .accessibilityHidden(true)
            Text(verbatim: BingleText.patternName(pattern.name))
            Spacer()
            if pattern.isWon {
                BingleTextTag(text: String(localized: "play_pattern_won"), emphasized: true)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

/// Start playing, or Resume with the number of Calls; disabled with a reason until a Card is complete
/// (spec 003 AC-1 to AC-3). A bar under the list (spec 012 AC-19).
private struct PlayEntryBar: View {
    let state: PlayEntryUiState
    let onPlay: () -> Void

    var body: some View {
        switch onEnum(of: state) {
        // Nothing while loading, once finished, or when the play state can't be read; the cards section still works.
        case .loading, .hidden, .error:
            EmptyView()
        case .disabled:
            bar {
                playButton(title: "action_start_playing").disabled(true)
                Text("detail_play_disabled")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        case .enabled(let enabled):
            bar {
                playButton(title: enabled.callCount == 0 ? "action_start_playing" : "action_resume")
                if enabled.callCount > 0 {
                    Text("detail_play_calls \(enabled.callCount)")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
        }
    }

    private func bar(@ViewBuilder content: () -> some View) -> some View {
        VStack(alignment: .leading, spacing: 8, content: content)
            .padding()
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(.bar)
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
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: false, shape: []),
                CardRow(id: "b", label: nil, number: 2, isDraft: true, isLuckyNumbers: false, shape: []),
            ]),
            luckyCards: CardListUiStateContent(rows: [
                CardRow(id: "l", label: nil, number: 1, isDraft: false, isLuckyNumbers: true, shape: Set(previewCells([2, 7, 10, 11, 13, 14, 17, 22]))),
            ]),
            playEntry: PlayEntryUiStateEnabled(callCount: 12),
            patterns: previewPatterns,
            onAddCard: {},
            onAddLuckyCard: {},
            onOpenCard: { _ in },
            onPlay: {},
            onEditGame: {},
            onDeleteGame: {},
            onChangePatterns: {}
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
            luckyCards: CardListUiStateEmpty.shared,
            playEntry: PlayEntryUiStateDisabled.shared,
            patterns: GamePatternsUiState(isLoading: false, loadFailed: true, active: [], picker: nil, saveFailed: false, bingo: nil),
            onAddCard: {},
            onAddLuckyCard: {},
            onOpenCard: { _ in },
            onPlay: {},
            onEditGame: {},
            onDeleteGame: {},
            onChangePatterns: {}
        )
    }
}

#Preview("Not found") {
    NavigationStack {
        GameDetailContent(state: GameDetailUiStateNotFound.shared, cards: CardListUiStateLoading.shared, luckyCards: CardListUiStateLoading.shared, playEntry: PlayEntryUiStateLoading.shared, patterns: previewPatterns, onAddCard: {}, onAddLuckyCard: {}, onOpenCard: { _ in }, onPlay: {}, onEditGame: {}, onDeleteGame: {}, onChangePatterns: {})
    }
}

private let previewPatterns = GamePatternsUiState(
    isLoading: false,
    loadFailed: false,
    active: [
        ActivePatternUi(id: "single_line", name: PatternNameBuiltIn(pattern: .singleLine), preview: previewCells([0, 1, 2, 3, 4]), isWon: true, isLucky: false),
        ActivePatternUi(id: "four_corners", name: PatternNameBuiltIn(pattern: .fourCorners), preview: previewCells([0, 4, 20, 24]), isWon: false, isLucky: false),
        ActivePatternUi(id: "lucky_plus", name: PatternNameCustom(text: "+"), preview: previewCells([2, 7, 10, 11, 13, 14, 17, 22]), isWon: false, isLucky: true),
    ],
    picker: nil,
    saveFailed: false,
    bingo: nil
)
