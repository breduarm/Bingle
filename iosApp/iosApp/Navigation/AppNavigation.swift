import SwiftUI

/// App-level navigation. Features expose views; only this layer navigates between them.
struct AppNavigation: View {
    enum Route: Hashable {
        case gameDetail(gameId: String)
        case play(gameId: String)
    }

    @State private var path: [Route] = []
    @State private var isCreatingGame = false
    /// Set when a Game is created; opened once the Create game sheet has gone.
    @State private var createdGameId: String?

    var body: some View {
        NavigationStack(path: $path) {
            HomeView(
                onCreateGame: { isCreatingGame = true }, // a Bool: a double tap can't open two sheets
                onOpenGame: { gameId in
                    // Ignore a second tap that would push the same Game twice.
                    guard path.last != .gameDetail(gameId: gameId) else { return }
                    path.append(.gameDetail(gameId: gameId))
                }
            )
            .navigationDestination(for: Route.self) { route in
                switch route {
                case .gameDetail(let gameId):
                    GameDetailView(gameId: gameId, onPlay: {
                        // Ignore a second tap that would push Play twice.
                        guard path.last != .play(gameId: gameId) else { return }
                        path.append(.play(gameId: gameId))
                    })
                case .play(let gameId):
                    // Back pops Play with no prompt: nothing in it is ever unsaved (spec 003 AC-33).
                    PlayView(gameId: gameId)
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

    private func openCreatedGame() {
        guard let gameId = createdGameId else { return }
        createdGameId = nil
        path.append(.gameDetail(gameId: gameId))
    }
}
