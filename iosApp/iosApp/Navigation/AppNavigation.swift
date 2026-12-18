import SwiftUI
import Shared

/// App-level navigation. Features expose views; only this layer navigates between them.
struct AppNavigation: View {
    enum Route: Hashable {
        /// Setup step 1 for a new Game (spec 012 AC-1).
        case createGame
        /// Setup step 1 for a saved Game. `visit` is new each time the step is placed, so a step 1 that was
        /// confirmed (and stays locked) is never the one back returns to (AC-9).
        case setupGame(gameId: String, visit: UUID)
        case setupCards(gameId: String)
        /// Setup step 3, the lucky Cards (spec 014 AC-1).
        case setupLuckyCards(gameId: String)
        case setupPatterns(gameId: String)
        case gameDetail(gameId: String)
        case play(gameId: String)
        case history
        case finishedGame(gameId: String)
        case settings
        case patterns
        /// `patternId` is nil for a new Pattern; `lucky` makes a new lucky Pattern (spec 014 AC-30a).
        case patternEditor(patternId: String?, lucky: Bool)
    }

    @State private var path: [Route] = []
    /// Home's model, created once per launch: its one-time "open Create game" effect must not be sent twice (spec 008).
    @State private var home = HomeModel()

    var body: some View {
        NavigationStack(path: $path) {
            HomeView(
                model: home,
                // Only from Home itself: a double tap pushes one Create game.
                onCreateGame: {
                    guard path.isEmpty else { return }
                    path.append(.createGame)
                },
                // Only over Home itself: a late effect never covers a screen the user has moved on to.
                // Pushed on the empty path, so back shows the empty Home (spec 008 AC-7, AC-8; plan R2).
                onLaunchCreateGame: {
                    guard path.isEmpty else { return }
                    path.append(.createGame)
                },
                // Spec 012 AC-15, AC-16: at its step, with the earlier steps under it, so back walks through them.
                // Only from Home itself: a second tap can't push the Game twice (plan R4).
                onOpenGame: { gameId, step in
                    guard path.isEmpty else { return }
                    path = Self.routes(opening: gameId, at: step)
                },
                // Only from Home itself: a quick History-then-Settings tap pushes one screen.
                onOpenHistory: {
                    guard path.isEmpty else { return }
                    path.append(.history)
                },
                onOpenSettings: {
                    guard path.isEmpty else { return }
                    path.append(.settings)
                }
            )
            .navigationDestination(for: Route.self) { route in
                switch route {
                case .createGame:
                    CreateGameView(
                        // AC-3: on to step 2, with the saved Game's step 1 under it, so back edits it (AC-9).
                        onCreated: { gameId in
                            guard path.last == .createGame else { return }
                            path = [.setupGame(gameId: gameId, visit: UUID()), .setupCards(gameId: gameId)]
                        },
                        onClose: {
                            guard path.last == .createGame else { return }
                            path.removeLast()
                        }
                    )
                case .setupGame(let gameId, let visit):
                    let isTop = { path.last == .setupGame(gameId: gameId, visit: visit) }
                    SetupGameView(
                        gameId: gameId,
                        // A fresh step 1 under step 2 on each Next.
                        onNext: {
                            guard isTop() else { return }
                            path = path.dropLast() + [.setupGame(gameId: gameId, visit: UUID()), .setupCards(gameId: gameId)]
                        },
                        // AC-9: back to Home; the Game stays saved. Pops only this screen, once.
                        onClose: {
                            guard isTop() else { return }
                            path.removeLast()
                        }
                    )
                case .setupCards(let gameId):
                    // AC-7, AC-8: Next or Skip for now. Back (the system one) returns to step 1.
                    SetupCardsView(gameId: gameId, onNext: {
                        guard path.last == .setupCards(gameId: gameId) else { return }
                        path.append(.setupLuckyCards(gameId: gameId))
                    })
                case .setupLuckyCards(let gameId):
                    // Spec 014 AC-1, AC-5: Next or Skip for now, on to the Patterns. Back returns to step 2.
                    SetupCardsView(gameId: gameId, lucky: true, onNext: {
                        guard path.last == .setupLuckyCards(gameId: gameId) else { return }
                        path.append(.setupPatterns(gameId: gameId))
                    })
                case .setupPatterns(let gameId):
                    // AC-11, AC-13: Done lands on Game detail, and back from there goes to Home.
                    SetupPatternsView(gameId: gameId, onDone: {
                        guard path.last == .setupPatterns(gameId: gameId) else { return }
                        path = [.gameDetail(gameId: gameId)]
                    })
                case .gameDetail(let gameId):
                    GameDetailView(
                        gameId: gameId,
                        onPlay: {
                            // Ignore a second tap that would push Play twice.
                            guard path.last != .play(gameId: gameId) else { return }
                            path.append(.play(gameId: gameId))
                        },
                        // A finished Game never shows here (spec 004 AC-7). Pops only this screen, once.
                        onFinished: {
                            guard path.last == .gameDetail(gameId: gameId) else { return }
                            path.removeLast()
                        },
                        // Spec 009 AC-7: back to Home.
                        onDeleted: {
                            guard path.last == .gameDetail(gameId: gameId) else { return }
                            path.removeLast()
                        }
                    )
                case .play(let gameId):
                    // Back pops Play with no prompt: nothing in it is ever unsaved (spec 003 AC-33).
                    PlayView(gameId: gameId, onFinished: {
                        // Land on History with the Game on top; back goes to Home (spec 004 AC-4).
                        guard path.last == .play(gameId: gameId) else { return }
                        path = [.history]
                    })
                case .history:
                    HistoryView(onOpenGame: { gameId in
                        guard path.last != .finishedGame(gameId: gameId) else { return }
                        path.append(.finishedGame(gameId: gameId))
                    })
                case .finishedGame(let gameId):
                    // Spec 009 AC-8: back to History.
                    FinishedGameView(gameId: gameId, onDeleted: {
                        guard path.last == .finishedGame(gameId: gameId) else { return }
                        path.removeLast()
                    })
                case .settings:
                    SettingsView(onOpenPatterns: {
                        guard path.last != .patterns else { return }
                        path.append(.patterns)
                    })
                case .patterns:
                    PatternLibraryView(
                        onNewPattern: { openPatternEditor(nil) },
                        onOpenPattern: { patternId in openPatternEditor(patternId) },
                        onNewLuckyPattern: { openPatternEditor(nil, lucky: true) }
                    )
                case .patternEditor(let patternId, let lucky):
                    // Saved, deleted or left: back to the library. Pops only the editor, once.
                    let close = {
                        guard path.last == .patternEditor(patternId: patternId, lucky: lucky) else { return }
                        path.removeLast()
                    }
                    PatternEditorView(patternId: patternId, lucky: lucky, onSaved: { _ in close() }, onClose: close)
                }
            }
        }
    }

    /// Home's row tap (spec 012 AC-15, AC-16): a finished setup opens Game detail; an unfinished one its step.
    private static func routes(opening gameId: String, at step: SetupStep) -> [Route] {
        switch step {
        case .done:
            [.gameDetail(gameId: gameId)]
        case .cards:
            [.setupGame(gameId: gameId, visit: UUID()), .setupCards(gameId: gameId)]
        // Spec 014 AC-33: a Game with a lucky Card resumes at step 4, one with regular Cards only at step 3.
        case .luckyCards:
            [.setupGame(gameId: gameId, visit: UUID()), .setupCards(gameId: gameId), .setupLuckyCards(gameId: gameId)]
        case .patterns:
            [
                .setupGame(gameId: gameId, visit: UUID()), .setupCards(gameId: gameId),
                .setupLuckyCards(gameId: gameId), .setupPatterns(gameId: gameId),
            ]
        }
    }

    private func openPatternEditor(_ patternId: String?, lucky: Bool = false) {
        // Only from the library, once: two quick taps on different rows can't push two editors.
        guard path.last == .patterns else { return }
        path.append(.patternEditor(patternId: patternId, lucky: lucky))
    }
}
