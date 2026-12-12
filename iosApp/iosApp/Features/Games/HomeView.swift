import SwiftUI
import Shared

struct HomeView: View {
    @State private var model = HomeModel()
    let onCreateGame: () -> Void
    let onOpenGame: (String) -> Void

    var body: some View {
        HomeContent(state: model.state, onCreateGame: onCreateGame, onOpenGame: onOpenGame)
            .task { await model.observe() }
    }
}

/// Stateless and previewable. No History or Settings entry points until specs 004 and 005 (AC-5).
struct HomeContent: View {
    let state: HomeUiState
    let onCreateGame: () -> Void
    let onOpenGame: (String) -> Void

    var body: some View {
        content
            .navigationTitle("home_title")
            .toolbar {
                // AC-4: the action stays available once Games exist, and after a read error.
                if showsToolbarAction {
                    ToolbarItem(placement: .primaryAction) {
                        Button("action_create_game", action: onCreateGame)
                    }
                }
            }
    }

    private var showsToolbarAction: Bool {
        switch onEnum(of: state) {
        case .content, .error: true
        case .loading, .empty: false
        }
    }

    @ViewBuilder
    private var content: some View {
        switch onEnum(of: state) {
        case .loading:
            // Local reads are near-instant: show nothing rather than flash a spinner.
            Color.clear
        case .empty:
            ContentUnavailableView {
                Label("home_empty_title", systemImage: "square.grid.3x3")
            } description: {
                Text("home_empty_body")
            } actions: {
                Button("action_create_game", action: onCreateGame)
                    .buttonStyle(.borderedProminent)
            }
        case .error:
            ContentUnavailableView("home_error", systemImage: "exclamationmark.triangle")
        case .content(let content):
            List(content.games, id: \.id) { game in
                Button {
                    onOpenGame(game.id)
                } label: {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(game.nickname)
                            .font(.headline)
                            .lineLimit(1)
                        Text(game.date.formattedMedium)
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                }
                .foregroundStyle(.primary)
            }
        }
    }
}

#Preview("Content") {
    NavigationStack {
        HomeContent(
            state: HomeUiStateContent(games: [
                GameRow(id: "1", nickname: "Friday at St. Mary's", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12)),
                GameRow(id: "2", nickname: "A very long nickname that fills forty ch", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 5)),
            ]),
            onCreateGame: {},
            onOpenGame: { _ in }
        )
    }
}

#Preview("Error") {
    NavigationStack {
        HomeContent(state: HomeUiStateError.shared, onCreateGame: {}, onOpenGame: { _ in })
    }
}

#Preview("Empty") {
    NavigationStack {
        HomeContent(state: HomeUiStateEmpty.shared, onCreateGame: {}, onOpenGame: { _ in })
    }
}
