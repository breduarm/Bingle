import Shared

/// Sample states for the Play previews. Kotlin defaults don't reach Swift, so each state lists every field.
enum PlayPreviews {
    static func card(id: String, number: Int32, label: String? = nil, marked: Set<Int32> = [14, 16, 17, 18, 61]) -> PlayCardUi {
        let numbers: [Int32?] = [14, 16, 31, 46, 61, 3, 17, 32, 47, 62, 11, 18, nil, 48, 63, 1, 19, 33, 49, 64, 7, 20, 34, 50, 65]
        let letters = ["B", "I", "N", "G", "O"]
        let cells = numbers.enumerated().map { index, value in
            PlayCellUi(
                number: value.map { KotlinInt(int: $0) },
                isFree: value == nil,
                isMarked: value.map { marked.contains($0) } ?? true,
                column: letters[index % 5],
                row: Int32(index / 5 + 1)
            )
        }
        return PlayCardUi(id: id, label: label, number: number, cells: cells)
    }

    static func state(
        isLoading: Bool = false,
        loadFailed: Bool = false,
        activePatterns: [PatternChipUi] = [],
        needsPatterns: Bool = false,
        entry: String = "",
        latestCall: LatestCallUi? = nil,
        recentCalls: [CallUi] = [],
        callCount: Int32 = 0,
        message: PlayMessage? = nil,
        cards: [PlayCardUi] = [],
        incompleteCards: Int32 = 0
    ) -> PlayUiState {
        PlayUiState(
            isLoading: isLoading,
            loadFailed: loadFailed,
            activePatterns: activePatterns,
            picker: nil,
            needsPatterns: needsPatterns,
            allPatternsWon: false,
            entry: entry,
            isEntryEnabled: !isLoading && !loadFailed,
            allNumbersCalled: false,
            canUndo: callCount > 0,
            latestCall: latestCall,
            recentCalls: recentCalls,
            callCount: callCount,
            allCalls: nil,
            message: message,
            saveFailed: false,
            cards: cards,
            incompleteCards: incompleteCards,
            bingo: nil,
            canFinish: callCount > 0,
            finishPrompt: nil,
            isFinishing: false,
            board: [],
            isBoardEnabled: false
        )
    }

    static let playing = state(
        activePatterns: [
            PatternChipUi(id: "single_line", name: PatternNameBuiltIn(pattern: .singleLine), isWon: false),
            PatternChipUi(id: "blackout", name: PatternNameBuiltIn(pattern: .blackout), isWon: true),
        ],
        entry: "5",
        latestCall: LatestCallUi(call: CallUi(number: 61, letter: "O"), markedCards: 2),
        recentCalls: [CallUi(number: 18, letter: "I"), CallUi(number: 17, letter: "I"), CallUi(number: 14, letter: "B")],
        callCount: 5,
        message: PlayMessageAlreadyCalled(call: CallUi(number: 7, letter: "B")),
        cards: [card(id: "a", number: 1), card(id: "b", number: 2, label: "Blue 0042")],
        incompleteCards: 1
    )

    static let firstOpen = state(needsPatterns: true, cards: [card(id: "a", number: 1, marked: [])])

    static let loadFailed = state(loadFailed: true)

    static let bingo = BingoUi(wins: [
        WinUi(
            card: card(id: "a", number: 1, marked: [16, 17, 18, 19, 20]),
            patternName: PatternNameBuiltIn(pattern: .singleLine),
            winningCells: [1, 6, 11, 16, 21].map { KotlinInt(int: $0) }
        ),
    ])
}
