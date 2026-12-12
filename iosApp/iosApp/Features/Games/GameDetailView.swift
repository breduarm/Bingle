import SwiftUI
import Shared

struct GameDetailView: View {
    @State private var model: GameDetailModel

    init(gameId: String) {
        _model = State(initialValue: GameDetailModel(gameId: gameId))
    }

    var body: some View {
        GameDetailContent(state: model.state)
            .task { await model.observe() }
    }
}

/// Header and an empty Cards state only. "Add card" and "Play" arrive with specs 002 and 003 (AC-18).
struct GameDetailContent: View {
    let state: GameDetailUiState

    var body: some View {
        content
            .navigationBarTitleDisplayMode(.inline)
    }

    @ViewBuilder
    private var content: some View {
        switch onEnum(of: state) {
        case .loading:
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
                Section("detail_cards_title") {
                    Text("detail_cards_empty")
                        .foregroundStyle(.secondary)
                }
            }
        }
    }
}

#Preview("Content") {
    NavigationStack {
        GameDetailContent(
            state: GameDetailUiStateContent(nickname: "Friday at St. Mary's", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12))
        )
    }
}

#Preview("Not found") {
    NavigationStack {
        GameDetailContent(state: GameDetailUiStateNotFound.shared)
    }
}
