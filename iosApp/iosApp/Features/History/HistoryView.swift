import SwiftUI
import Shared

struct HistoryView: View {
    @State private var model = HistoryModel()
    let onOpenGame: (String) -> Void

    var body: some View {
        HistoryContent(state: model.state, onOpenGame: onOpenGame)
            .task { await model.observe() }
    }
}

/// Finished Games, most recently finished first (spec 004 AC-11 to AC-13). Stateless and previewable.
struct HistoryContent: View {
    let state: HistoryUiState
    let onOpenGame: (String) -> Void

    var body: some View {
        content.navigationTitle("history_title")
    }

    @ViewBuilder
    private var content: some View {
        switch onEnum(of: state) {
        case .loading:
            // Local reads are near-instant: show nothing rather than flash a spinner.
            Color.clear
        case .empty:
            ContentUnavailableView {
                Label("history_empty_title", systemImage: "clock.arrow.circlepath")
            } description: {
                Text("history_empty_body")
            }
        case .error:
            ContentUnavailableView("history_error", systemImage: "exclamationmark.triangle")
        case .content(let content):
            // The stack keeps this list alive under the Finished game view, so back keeps the scroll (AC-13).
            List(content.rows, id: \.gameId) { row in
                Button {
                    onOpenGame(row.gameId)
                } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(verbatim: row.nickname).lineLimit(1).truncationMode(.tail)
                            Text(verbatim: row.date.formattedMedium).font(.subheadline).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text(verbatim: HistoryText.winCount(row.winCount)).font(.subheadline)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .frame(minHeight: 48)
            }
        }
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

#Preview("Content") {
    NavigationStack {
        HistoryContent(
            state: HistoryUiStateContent(rows: [
                HistoryRowUi(gameId: "1", nickname: "Friday at St. Mary's", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 12), winCount: 2),
                HistoryRowUi(gameId: "2", nickname: "A very long nickname that fills forty ch", date: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 5), winCount: 0),
            ]),
            onOpenGame: { _ in }
        )
    }
}

#Preview("Empty") {
    NavigationStack { HistoryContent(state: HistoryUiStateEmpty.shared, onOpenGame: { _ in }) }
}

#Preview("Error") {
    NavigationStack { HistoryContent(state: HistoryUiStateError.shared, onOpenGame: { _ in }) }
}

#Preview("Loading") {
    NavigationStack { HistoryContent(state: HistoryUiStateLoading.shared, onOpenGame: { _ in }) }
}
