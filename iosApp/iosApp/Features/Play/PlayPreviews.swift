import Shared

/// Sample states for the Play previews. Kotlin defaults don't reach Swift, so each state lists every field.
enum PlayPreviews {
    static func card(
        id: String, number: Int32, label: String? = nil, marked: Set<Int32> = [14, 16, 17, 18, 61], won: Set<Int32> = [],
        lucky: Bool = false
    ) -> PlayCardUi {
        let numbers: [Int32?] = [14, 16, 31, 46, 61, 3, 17, 32, 47, 62, 11, 18, nil, 48, 63, 1, 19, 33, 49, 64, 7, 20, 34, 50, 65]
        let letters = ["B", "I", "N", "G", "O"]
        let cells = numbers.enumerated().map { index, value in
            PlayCellUi(
                number: value.map { KotlinInt(int: $0) },
                isFree: value == nil,
                isMarked: value.map { marked.contains($0) } ?? true,
                column: letters[index % 5],
                row: Int32(index / 5 + 1),
                isWon: won.contains(Int32(index))
            )
        }
        return PlayCardUi(
            id: id, label: label, number: number, cells: cells,
            wonCells: won.sorted().map { KotlinInt(int: $0) },
            isLuckyNumbers: lucky
        )
    }

    static func state(
        isLoading: Bool = false,
        loadFailed: Bool = false,
        activePatterns: [PatternChipUi] = [],
        needsPatterns: Bool = false,
        called: Set<Int32> = [],
        latestCall: LatestCallUi? = nil,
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
            allNumbersCalled: false,
            latestCall: latestCall,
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
            board: board(called: called),
            isBoardEnabled: !isLoading && !loadFailed && !needsPatterns,
            cardDetail: nil
        )
    }

    static let playing = state(
        activePatterns: [
            PatternChipUi(id: "single_line", name: PatternNameBuiltIn(pattern: .singleLine), isWon: false, isLucky: false),
            PatternChipUi(id: "blackout", name: PatternNameBuiltIn(pattern: .blackout), isWon: true, isLucky: false),
        ],
        called: [14, 16, 17, 18, 61],
        latestCall: LatestCallUi(call: CallUi(number: 61, letter: "O"), markedCards: 2),
        callCount: 5,
        message: PlayMessageRemoved(call: CallUi(number: 7, letter: "B")),
        cards: (1...6).map { card(id: "c\($0)", number: Int32($0), label: $0 == 2 ? "Blue 0042" : nil) },
        incompleteCards: 1
    )

    static func board(called: Set<Int32>) -> [BoardGroupUi] {
        ["B", "I", "N", "G", "O"].enumerated().map { index, letter in
            let first = Int32(index * 15 + 1)
            return BoardGroupUi(
                letter: letter,
                numbers: (first..<first + 15).map { BoardNumberUi(number: $0, isCalled: called.contains($0)) }
            )
        }
    }

    static let saveFailed: PlayUiState = {
        let s = playing
        return PlayUiState(
            isLoading: s.isLoading, loadFailed: s.loadFailed, activePatterns: s.activePatterns, picker: nil,
            needsPatterns: false, allPatternsWon: false, allNumbersCalled: false, latestCall: s.latestCall,
            callCount: s.callCount, allCalls: nil, message: nil, saveFailed: true, cards: s.cards,
            incompleteCards: s.incompleteCards, bingo: nil, canFinish: true, finishPrompt: nil, isFinishing: false,
            board: s.board, isBoardEnabled: true, cardDetail: nil
        )
    }()

    static let allCalled: PlayUiState = {
        let s = playing
        return PlayUiState(
            isLoading: false, loadFailed: false, activePatterns: s.activePatterns, picker: nil,
            needsPatterns: false, allPatternsWon: false, allNumbersCalled: true,
            latestCall: LatestCallUi(call: CallUi(number: 75, letter: "O"), markedCards: 0),
            callCount: 75, allCalls: nil, message: nil, saveFailed: false, cards: s.cards,
            incompleteCards: 0, bingo: nil, canFinish: true, finishPrompt: nil, isFinishing: false,
            board: board(called: Set(1...75)), isBoardEnabled: true, cardDetail: nil
        )
    }()

    static let cardDetail = CardDetailUi(
        card: card(id: "a", number: 2, label: "Blue 0042", marked: [14, 16, 31, 46, 61, 3, 18], won: [0, 1, 2, 3, 4]),
        wins: [CardWinUi_(patternName: PatternNameBuiltIn(pattern: .singleLine), call: CallUi(number: 61, letter: "O"), isLucky: false)],
        deletePromptOpen: false,
        isDeleting: false
    )

    static let firstOpen = state(needsPatterns: true, cards: [card(id: "a", number: 1, marked: [])])

    static let loadFailed = state(loadFailed: true)

    static let bingo = BingoUi(wins: [
        WinUi(
            card: card(id: "a", number: 1, marked: [16, 17, 18, 19, 20]),
            patternName: PatternNameBuiltIn(pattern: .singleLine),
            winningCells: [1, 6, 11, 16, 21].map { KotlinInt(int: $0) },
            isLuckyPattern: false
        ),
    ])
}

extension PlayPreviews {
    /// Spec 014 AC-24, AC-27: a lucky win, its chip and the tagged lucky Card after the regular ones.
    static let luckyWon = state(
        activePatterns: [
            PatternChipUi(id: "single_line", name: PatternNameBuiltIn(pattern: .singleLine), isWon: false, isLucky: false),
            PatternChipUi(id: "pair", name: PatternNameCustom(text: "Diagonal ends"), isWon: true, isLucky: true),
        ],
        called: [14, 65],
        latestCall: LatestCallUi(call: CallUi(number: 65, letter: "O"), markedCards: 2),
        callCount: 2,
        cards: [card(id: "a", number: 1, marked: [14, 65]), card(id: "l", number: 1, marked: [14, 65], won: [0, 24], lucky: true)]
    )

    static let luckyBingo = BingoUi(wins: [
        WinUi(
            card: card(id: "l", number: 1, marked: [14, 65], won: [0, 24], lucky: true),
            patternName: PatternNameCustom(text: "Diagonal ends"),
            winningCells: [0, 24].map { KotlinInt(int: $0) },
            isLuckyPattern: true
        ),
    ])
}

/// Pattern cells for previews of `PatternOptionUi` and `ActivePatternUi`.
func previewCells(_ cells: [Int32]) -> [KotlinInt] { cells.map { KotlinInt(int: $0) } }
