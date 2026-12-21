import SwiftUI
import Shared

/// The cards section of Game detail (spec 002 AC-2, AC-4 to AC-8), as a `List` section. With `lucky`, the Game's lucky
/// Cards under "Lucky numbers", each with its shape (spec 014 AC-3, AC-25).
struct CardListSection: View {
    let state: CardListUiState
    var lucky = false
    /// Game detail's lucky section has its own "Add lucky card" (spec 014 AC-25); setup step 3 has it in the toolbar.
    var showsAddInHeader = false
    /// With it, "Add card" is the menu of spec 006 AC-1: "Enter manually" is `onAddCard`, the others import.
    var onImport: ((ImportSource) -> Void)?
    let onAddCard: () -> Void
    let onOpenCard: (String) -> Void

    var body: some View {
        Section {
            switch onEnum(of: state) {
            case .loading:
                // Local reads are near-instant: show nothing rather than flash a spinner.
                EmptyView()
            case .empty:
                VStack(alignment: .leading, spacing: 4) {
                    Text(lucky ? "lucky_cards_empty" : "detail_cards_empty")
                    Text(lucky ? "lucky_cards_empty_body" : "cards_empty_body")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                addControl {
                    Label(lucky ? "action_add_lucky_card" : "action_add_card", systemImage: "plus")
                }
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
        } header: {
            if lucky {
                HStack {
                    Text("card_tag_lucky")
                    Spacer()
                    // With no Card yet the section's own button offers it.
                    if showsAddInHeader, case .content = onEnum(of: state) {
                        addControl {
                            Text("action_add_lucky_card")
                                .frame(minHeight: 44)
                                .contentShape(Rectangle())
                        }
                        .font(.subheadline.weight(.semibold))
                        .textCase(nil)
                    }
                }
            } else {
                Text("detail_cards_title")
            }
        }
    }

    @ViewBuilder
    private func addControl<Content: View>(@ViewBuilder label: @escaping () -> Content) -> some View {
        if let onImport {
            AddCardMenu(onManual: onAddCard, onImport: onImport, label: label)
        } else {
            Button(action: onAddCard, label: label)
        }
    }
}

private struct CardRowView: View {
    let row: CardRow

    var body: some View {
        HStack(spacing: 8) {
            if row.isLuckyNumbers, !row.shape.isEmpty {
                // The row's name says the rest; the shape is a picture of the numbers.
                PatternPreview(cells: Set(row.shape.map { $0.int32Value }))
                    .accessibilityHidden(true)
            }
            // A long label is cut with an ellipsis so it never breaks the row.
            Text(verbatim: BingleText.cardTitle(label: row.label, number: row.number, lucky: row.isLuckyNumbers))
                .lineLimit(1)
            Spacer(minLength: 8)
            if row.isDraft {
                BingleTag(text: "card_badge_incomplete", emphasized: true)
            }
            // Spec 014 AC-9: tagged anywhere a lucky Card is listed.
            if row.isLuckyNumbers {
                BingleTag(text: "card_tag_lucky")
            }
        }
    }
}

private let plusShape: Set<KotlinInt> = Set([2, 7, 10, 11, 13, 14, 17, 22].map { KotlinInt(int: $0) })

#Preview("Cards") {
    List {
        CardListSection(
            state: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: false, shape: []),
                CardRow(id: "b", label: "Blue 0042 with a very long label", number: 2, isDraft: false, isLuckyNumbers: false, shape: []),
                CardRow(id: "c", label: nil, number: 3, isDraft: true, isLuckyNumbers: false, shape: []),
            ]),
            onAddCard: {},
            onOpenCard: { _ in }
        )
    }
}

#Preview("Lucky cards") {
    List {
        CardListSection(
            state: CardListUiStateContent(rows: [
                CardRow(id: "a", label: nil, number: 1, isDraft: false, isLuckyNumbers: true, shape: plusShape),
                CardRow(id: "b", label: "Green 7", number: 2, isDraft: true, isLuckyNumbers: true, shape: []),
            ]),
            lucky: true,
            showsAddInHeader: true,
            onAddCard: {},
            onOpenCard: { _ in }
        )
    }
}

#Preview("No lucky cards") {
    List {
        CardListSection(state: CardListUiStateEmpty.shared, lucky: true, onAddCard: {}, onOpenCard: { _ in })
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
