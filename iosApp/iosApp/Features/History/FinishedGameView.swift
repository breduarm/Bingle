import SwiftUI
import Shared

struct FinishedGameView: View {
    @State private var model: FinishedGameModel
    /// "Edit game" is shown (spec 008 AC-2), as a sheet like Create game.
    @State private var isEditingGame = false
    private let gameId: String
    private let onDeleted: () -> Void

    /// `onDeleted`: the Game is deleted, so go back to History (spec 009 AC-8).
    init(gameId: String, onDeleted: @escaping () -> Void) {
        self.gameId = gameId
        self.onDeleted = onDeleted
        _model = State(initialValue: FinishedGameModel(gameId: gameId))
    }

    var body: some View {
        FinishedGameContent(
            state: model.state,
            onEditGame: { isEditingGame = true },
            onDeleteGame: { model.send(FinishedGameEventDeleteTapped.shared) }
        )
            .modifier(deleteAlerts)
            .task { await model.observe() }
            .task { await model.observeEffects(onDeleted: onDeleted) }
            .sheet(isPresented: $isEditingGame) {
                NavigationStack {
                    EditGameView(gameId: gameId, onClose: { isEditingGame = false })
                }
            }
    }
}

private extension FinishedGameView {
    /// A finished Game always asks first (spec 009 AC-5); the prompt counts its Cards and Calls.
    var deleteAlerts: DeleteGameAlerts {
        let game: FinishedGameUiStateContent? = if case .content(let game) = onEnum(of: model.state) { game } else { nil }
        return DeleteGameAlerts(
            prompt: game.map { DeleteGamePrompt(nickname: $0.nickname, date: $0.date, cardCount: Int32($0.cards.count), callCount: Int32($0.calls.count)) },
            isPromptShown: game?.isDeletePromptShown ?? false,
            failed: game?.deleteFailed ?? false,
            onConfirm: { model.send(FinishedGameEventDeleteConfirmed.shared) },
            onDismiss: { model.send(FinishedGameEventDeleteDismissed.shared) },
            onErrorShown: { model.send(FinishedGameEventDeleteErrorShown.shared) }
        )
    }
}

/// A finished Game, read-only (spec 004 AC-14 to AC-18): Play with the input removed. Nothing here can
/// change its play, so there is no keypad or Undo; only the nickname and date can be edited (spec 008 AC-2).
/// Stateless and previewable.
struct FinishedGameContent: View {
    let state: FinishedGameUiState
    let onEditGame: () -> Void
    let onDeleteGame: () -> Void

    var body: some View {
        content
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if case .content(let game) = onEnum(of: state) {
                    ToolbarItem(placement: .primaryAction) {
                        Button("action_edit_game", action: onEditGame).disabled(game.isDeleting)
                    }
                    // Spec 009 AC-2.
                    ToolbarItem(placement: .primaryAction) {
                        GameOverflowMenu(isDisabled: game.isDeleting, onDeleteGame: onDeleteGame)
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
            ContentUnavailableView("finished_not_found", systemImage: "questionmark.circle")
        case .error:
            ContentUnavailableView("finished_error", systemImage: "exclamationmark.triangle")
        case .content(let content):
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 16) {
                    FinishedHeader(content: content)
                    FinishedWins(wins: content.wins)
                    if !content.patterns.isEmpty { FinishedPatterns(patterns: content.patterns) }
                    FinishedCalls(calls: content.calls)
                    Text("finished_cards").font(.headline).accessibilityAddTraits(.isHeader)
                    // One row per Card, so a Game with 36 Cards scrolls smoothly (AC-21).
                    ForEach(content.cards, id: \.id) { FinishedCardView(card: $0) }
                }
                .padding()
            }
        }
    }
}

private struct FinishedHeader: View {
    let content: FinishedGameUiStateContent

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(verbatim: content.nickname).font(.title2).accessibilityAddTraits(.isHeader)
            Text("finished_played_on \(content.date.formattedMedium)")
            Text("finished_finished_on \(content.finishedAt.formattedMediumShort)")
        }
    }
}

/// Each win is one item, read as "Card 2, Single line, winning call B 7" (AC-15, UX notes).
private struct FinishedWins: View {
    let wins: [FinishedWinUi]

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("finished_wins").font(.headline).accessibilityAddTraits(.isHeader)
            if wins.isEmpty {
                Text("finished_no_bingo")
            }
            ForEach(Array(wins.enumerated()), id: \.offset) { _, win in
                let card = BingleText.cardTitle(label: win.cardLabel, number: win.cardNumber, lucky: win.isLuckyCard)
                let pattern = BingleText.patternName(win.patternName, lucky: win.isLuckyPattern)
                Text("finished_win \(card) \(pattern) \(BingleText.call(letter: win.call.letter, number: win.call.number))")
                    .accessibilityLabel(Text("finished_win_description \(card) \(pattern) \(win.call.letter) \(win.call.number)"))
            }
        }
    }
}

/// Every active Pattern, "Won" or "Not won" in words, not color alone (AC-18).
private struct FinishedPatterns: View {
    let patterns: [PatternResultUi]

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("finished_patterns").font(.headline).accessibilityAddTraits(.isHeader)
            ForEach(patterns, id: \.id) { pattern in
                let name = BingleText.patternName(pattern.name, lucky: pattern.isLucky)
                let result = String(localized: pattern.isWon ? "play_pattern_won" : "finished_pattern_not_won")
                BingleTextTag(text: String(localized: "play_pattern_chip_won \(name) \(result)"), emphasized: pattern.isWon)
            }
        }
    }
}

/// Compact numbered chips, first Call first, read as "B 7, call 1 of 20" (AC-16).
private struct FinishedCalls: View {
    let calls: [FinishedCallUi]

    private let columns = [GridItem(.adaptive(minimum: 76), spacing: 8)]

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .firstTextBaseline) {
                Text("finished_calls").font(.headline).accessibilityAddTraits(.isHeader)
                Text("play_call_count \(Int32(calls.count))").font(.subheadline).foregroundStyle(.secondary)
            }
            LazyVGrid(columns: columns, alignment: .leading, spacing: 8) {
                ForEach(calls, id: \.position) { call in
                    Text("finished_call \(call.position) \(call.letter) \(call.number)")
                        .font(.subheadline.monospacedDigit())
                        .frame(maxWidth: .infinity, minHeight: 32)
                        .background(BingleColors.tagBackground, in: RoundedRectangle(cornerRadius: 6))
                        .accessibilityLabel(Text("finished_call_description \(call.letter) \(call.number) \(call.position) \(Int32(calls.count))"))
                }
            }
        }
    }
}

/// A played Card is marked by the Game's Calls, with its wins named and their shapes outlined. A Draft is
/// shown as saved, unmarked, with "Incomplete" and "Not played" in words (AC-17).
private struct FinishedCardView: View {
    let card: FinishedCardUi

    private var title: String { BingleText.cardTitle(label: card.label, number: card.number, lucky: card.isLuckyNumbers) }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(verbatim: title).font(.headline).lineLimit(1)
                if card.isDraft { BingleTag(text: "card_badge_incomplete", emphasized: true) }
                // Spec 014 AC-28.
                if card.isLuckyNumbers { BingleTag(text: "card_tag_lucky") }
            }
            if card.isDraft {
                Text("finished_not_played").font(.subheadline)
            } else if !card.wins.isEmpty {
                let names = card.wins.map { BingleText.patternName($0.patternName, lucky: $0.isLucky) }.joined(separator: ", ")
                Text("finished_card_won \(names)").font(.subheadline)
            }
            ReadOnlyCardGridView(
                cells: card.cells.map {
                    GridCell(number: $0.number?.int32Value, isFree: $0.isFree, isMarked: $0.isMarked, column: $0.column, row: $0.row)
                },
                description: card.isDraft
                    ? String(localized: "finished_draft_description \(title)")
                    : String(localized: "play_card_description \(title)"),
                winningCells: Set(card.wins.flatMap { $0.winningCells.map { $0.int32Value } })
            )
        }
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

private enum FinishedPreviews {
    static let rows: [[Int32?]] = [
        [14, 16, 31, 46, 61], [3, 17, 32, 47, 62], [11, 18, nil, 48, 63], [1, 19, 33, 49, 64], [7, 20, 34, 50, 65],
    ]
    static let called: [Int32] = [52, 1, 19, 33, 49, 64, 14, 17, 65, 61, 47, 7]
    static let letters = ["B", "I", "N", "G", "O"]

    static var calls: [FinishedCallUi] {
        called.enumerated().map { FinishedCallUi(position: Int32($0.offset + 1), number: $0.element, letter: letters[Int(($0.element - 1) / 15)]) }
    }

    static func card(_ id: String, number: Int32, isDraft: Bool = false, wins: [CardWinUi] = []) -> FinishedCardUi {
        var cells: [FinishedCellUi] = []
        for (row, values) in rows.enumerated() {
            for (column, value) in values.enumerated() {
                let isFree = value == nil
                cells.append(FinishedCellUi(
                    number: value.map { KotlinInt(int: $0) },
                    isFree: isFree,
                    isMarked: !isDraft && (isFree || called.contains(value ?? -1)),
                    column: letters[column],
                    row: Int32(row + 1)
                ))
            }
        }
        return FinishedCardUi(id: id, label: nil, number: number, isDraft: isDraft, cells: cells, wins: wins, isLuckyNumbers: false)
    }

    static let singleLine = PatternNameBuiltIn(pattern: .singleLine)

    static var content: FinishedGameUiStateContent {
        FinishedGameUiStateContent(
            nickname: "Friday at St. Mary's",
            date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12),
            finishedAt: Kotlinx_datetimeLocalDateTime(year: 2026, month: 12, day: 14, hour: 21, minute: 30, second: 0, nanosecond: 0),
            wins: [FinishedWinUi(cardLabel: nil, cardNumber: 1, patternName: singleLine, call: calls[5], isLuckyCard: false, isLuckyPattern: false)],
            patterns: [
                PatternResultUi(id: "single_line", name: singleLine, isWon: true, isLucky: false),
                PatternResultUi(id: "x", name: PatternNameBuiltIn(pattern: .x), isWon: false, isLucky: false),
            ],
            calls: calls,
            cards: [
                card("a", number: 1, wins: [CardWinUi(patternName: singleLine, winningCells: [15, 16, 17, 18, 19].map { KotlinInt(int: $0) }, isLucky: false)]),
                card("d", number: 2, isDraft: true),
            ],
            isDeletePromptShown: false,
            isDeleting: false,
            deleteFailed: false
        )
    }
}

#Preview("Content") {
    NavigationStack { FinishedGameContent(state: FinishedPreviews.content, onEditGame: {}, onDeleteGame: {}) }
}

#Preview("Error") {
    NavigationStack { FinishedGameContent(state: FinishedGameUiStateError.shared, onEditGame: {}, onDeleteGame: {}) }
}

#Preview("Not found") {
    NavigationStack { FinishedGameContent(state: FinishedGameUiStateNotFound.shared, onEditGame: {}, onDeleteGame: {}) }
}

#Preview("Loading") {
    NavigationStack { FinishedGameContent(state: FinishedGameUiStateLoading.shared, onEditGame: {}, onDeleteGame: {}) }
}
