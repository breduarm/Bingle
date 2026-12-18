import SwiftUI
import Shared

/// The cards section of Game detail (spec 002 AC-2, AC-4 to AC-8), as a `List` section.
struct CardListSection: View {
    let state: CardListUiState
    let onAddCard: () -> Void
    let onOpenCard: (String) -> Void

    var body: some View {
        Section("detail_cards_title") {
            switch onEnum(of: state) {
            case .loading:
                // Local reads are near-instant: show nothing rather than flash a spinner.
                EmptyView()
            case .empty:
                VStack(alignment: .leading, spacing: 4) {
                    Text("detail_cards_empty")
                    Text("cards_empty_body")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                Button("action_add_card", systemImage: "plus", action: onAddCard)
            case .error:
                Text("cards_error")
            case .content(let content):
                ForEach(content.rows, id: \.id) { row in
                    Button {
                        onOpenCard(row.id)
                    } label: {
                        CardRowView(row: row)
                    }
                    .foregroundStyle(.primary)
                }
            }
        }
    }
}

private struct CardRowView: View {
    let row: CardRow

    var body: some View {
        HStack(spacing: 8) {
            // A long label is cut with an ellipsis so it never breaks the row.
            Group {
                if let label = row.label {
                    Text(verbatim: label)
                } else {
                    Text("card_row_default \(row.number)")
                }
            }
            .lineLimit(1)
            Spacer(minLength: 8)
            if row.isDraft {
                BingleTag(text: "card_badge_incomplete", emphasized: true)
            }
            if row.isLuckyNumbers {
                BingleTag(text: "card_tag_lucky")
            }
        }
    }
}

#Preview("Cards") {
    List {
        CardListSection(
            state: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: false, shape: []),
                CardRow(id: "b", label: "Blue 0042 with a very long label", number: 2, isDraft: false, isLuckyNumbers: true, shape: []),
                CardRow(id: "c", label: nil, number: 3, isDraft: true, isLuckyNumbers: false, shape: []),
            ]),
            onAddCard: {},
            onOpenCard: { _ in }
        )
    }
}

#Preview("Error") {
    List {
        CardListSection(state: CardListUiStateError.shared, onAddCard: {}, onOpenCard: { _ in })
    }
}

#Preview("No cards") {
    List {
        CardListSection(state: CardListUiStateEmpty.shared, onAddCard: {}, onOpenCard: { _ in })
    }
}
