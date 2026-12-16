import SwiftUI
import Shared

struct HomeView: View {
    /// Owned by `AppNavigation`, so it is created once per launch, not on every navigation re-render.
    let model: HomeModel
    let onCreateGame: () -> Void
    /// Spec 008 AC-7: the app opened with no active Games.
    let onLaunchCreateGame: () -> Void
    /// Spec 012 AC-15, AC-16: an unfinished Game opens at its setup step.
    let onOpenGame: (_ gameId: String, _ step: SetupStep) -> Void
    let onOpenHistory: () -> Void
    let onOpenSettings: () -> Void
    @State private var deleteFailed = false

    var body: some View {
        HomeContent(
            state: model.state,
            onCreateGame: onCreateGame,
            onOpenGame: onOpenGame,
            onOpenHistory: onOpenHistory,
            onOpenSettings: onOpenSettings,
            onDeleteGame: { id in model.send(HomeEventDeleteGame(id: id)) }
        )
            .task { await model.observe() }
            // Create game as a sheet over Home, so Cancel shows the empty Home (spec 008 AC-7, AC-8).
            .task { await model.observeEffects(onOpenCreateGame: onLaunchCreateGame, onDeleteFailed: { deleteFailed = true }) }
            .deleteGameErrorAlert(isPresented: $deleteFailed)
    }
}

/// Stateless and previewable. History (spec 004 AC-8, AC-9) and Settings (spec 005 AC-1) are always offered.
struct HomeContent: View {
    let state: HomeUiState
    let onCreateGame: () -> Void
    /// Spec 012 AC-15, AC-16: an unfinished Game opens at its setup step.
    let onOpenGame: (_ gameId: String, _ step: SetupStep) -> Void
    let onOpenHistory: () -> Void
    let onOpenSettings: () -> Void
    let onDeleteGame: (String) -> Void

    var body: some View {
        content
            .navigationTitle("home_title")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("home_history", action: onOpenHistory)
                }
                ToolbarItem(placement: .topBarLeading) {
                    Button("home_settings", action: onOpenSettings)
                }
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
                    onOpenGame(game.id, game.setupStep)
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
                // Spec 009 AC-3, AC-5b.
                .modifier(DeleteSwipeAction { onDeleteGame(game.id) })
            }
        }
    }
}

#Preview("Content") {
    NavigationStack {
        HomeContent(
            state: HomeUiStateContent(games: [
                GameRow(id: "1", nickname: "Friday at St. Mary's", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12), setupStep: .done),
                GameRow(id: "2", nickname: "A very long nickname that fills forty ch", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 5), setupStep: .cards),
            ]),
            onCreateGame: {},
            onOpenGame: { _, _ in },
            onOpenHistory: {},
            onOpenSettings: {},
            onDeleteGame: { _ in }
        )
    }
}

#Preview("Error") {
    NavigationStack {
        HomeContent(state: HomeUiStateError.shared, onCreateGame: {}, onOpenGame: { _, _ in }, onOpenHistory: {}, onOpenSettings: {}, onDeleteGame: { _ in })
    }
}

#Preview("Empty") {
    NavigationStack {
        HomeContent(state: HomeUiStateEmpty.shared, onCreateGame: {}, onOpenGame: { _, _ in }, onOpenHistory: {}, onOpenSettings: {}, onDeleteGame: { _ in })
    }
}
