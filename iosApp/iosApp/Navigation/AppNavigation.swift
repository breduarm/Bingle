import SwiftUI

/// App-level navigation. Features expose views; only this layer navigates between them.
struct AppNavigation: View {
    enum Route: Hashable {
        case gameDetail(gameId: String)
        case play(gameId: String)
        case history
        case finishedGame(gameId: String)
        case settings
        case patterns
        /// `patternId` is nil for a new Pattern.
        case patternEditor(patternId: String?)
    }

    @State private var path: [Route] = []
    @State private var isCreatingGame = false
    /// Home's model, created once per launch: its one-time "open Create game" effect must not be sent twice (spec 008).
    @State private var home = HomeModel()
    /// Set when a Game is created; opened once the Create game sheet has gone.
    @State private var createdGameId: String?

    var body: some View {
        NavigationStack(path: $path) {
            HomeView(
                model: home,
                onCreateGame: { isCreatingGame = true }, // a Bool: a double tap can't open two sheets
                // Only over Home itself: a late effect never covers a screen the user has moved on to.
                onLaunchCreateGame: {
                    guard path.isEmpty else { return }
                    isCreatingGame = true
                },
                onOpenGame: { gameId in
                    // Ignore a second tap that would push the same Game twice.
                    guard path.last != .gameDetail(gameId: gameId) else { return }
                    path.append(.gameDetail(gameId: gameId))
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
                        onOpenPattern: { patternId in openPatternEditor(patternId) }
                    )
                case .patternEditor(let patternId):
                    // Saved, deleted or left: back to the library. Pops only the editor, once.
                    let close = {
                        guard path.last == .patternEditor(patternId: patternId) else { return }
                        path.removeLast()
                    }
                    PatternEditorView(patternId: patternId, onSaved: { _ in close() }, onClose: close)
                }
            }
        }
        .sheet(isPresented: $isCreatingGame, onDismiss: openCreatedGame) {
            NavigationStack {
                CreateGameView(
                    // Close the sheet, then show Game detail; back returns to Home (AC-10, AC-17).
                    onCreated: { gameId in
                        createdGameId = gameId
                        isCreatingGame = false
                    },
                    onClose: { isCreatingGame = false }
                )
            }
        }
    }

    private func openPatternEditor(_ patternId: String?) {
        // Only from the library, once: two quick taps on different rows can't push two editors.
        guard path.last == .patterns else { return }
        path.append(.patternEditor(patternId: patternId))
    }

    private func openCreatedGame() {
        guard let gameId = createdGameId else { return }
        createdGameId = nil
        path.append(.gameDetail(gameId: gameId))
    }
}
