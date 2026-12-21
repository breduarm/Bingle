import Shared
import SwiftUI

/// One Card of the review (AC-25, AC-26): its name, where it was found, a small grid beside the printed region it was
/// read from, and its flags in words. A tap opens it in the editor (AC-28); "More options" moves or removes it.
struct ImportCardRow: View {
    let card: ImportCardUi
    let lucky: Bool
    let region: UIImage?
    let send: (ImportEvent) -> Void
    let onOpen: () -> Void

    /// The grid and the region side by side, with the menu, fit a 375pt-wide phone row.
    private static let previewSide: CGFloat = 124

    var body: some View {
        HStack(alignment: .top, spacing: 8) {
            Button(action: onOpen) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(verbatim: ImportText.name(card, lucky: lucky)).font(.headline)
                    Text(verbatim: ImportText.place(card)).font(.subheadline).foregroundStyle(.secondary)
                    HStack(alignment: .top, spacing: 12) {
                        ImportCardGrid(cells: card.cells, width: Self.previewSide)
                        if let region {
                            Image(uiImage: region)
                                .resizable()
                                .scaledToFit()
                                .frame(width: Self.previewSide, height: Self.previewSide)
                        }
                    }
                    if let pattern = card.luckyPatternName {
                        Text("editor_lucky_pattern_description \(pattern)").font(.subheadline)
                    }
                    let words = ImportText.flagWords(card)
                    if !words.isEmpty {
                        TagFlow {
                            ForEach(words, id: \.self) { FlagTag(text: $0) }
                        }
                    }
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            // AC-46: one element, read in words, with the moves in the actions rotor.
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Text(verbatim: ImportText.description(card, lucky: lucky)))
            .accessibilityHint(Text("import_editor_title"))
            .accessibilityAddTraits(.isButton)
            .accessibilityAction(named: Text(lucky ? "import_move_to_regular" : "import_move_to_lucky"), move)
            .accessibilityAction(named: Text("import_remove"), remove)
            Spacer(minLength: 0)
            Menu {
                Button(lucky ? "import_move_to_regular" : "import_move_to_lucky", action: move)
                Button("import_remove", role: .destructive, action: remove)
            } label: {
                Image(systemName: "ellipsis.circle")
                    .imageScale(.large)
                    .frame(minWidth: 44, minHeight: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(Text("action_more_options"))
        }
        .padding(.vertical, 4)
    }

    /// AC-30, AC-31.
    private func move() {
        send(lucky ? ImportEventMoveToRegular(key: card.key) : ImportEventMoveToLucky(key: card.key))
    }

    private func remove() {
        send(ImportEventRemove(key: card.key))
    }
}

/// A compact 5×5 preview. A Cell to check or invalid shows "!", print that couldn't be read "✕", a missing number "?",
/// and FREE "★": marks, not color alone (AC-26). The words are under the grid. Hidden from VoiceOver: the row says it.
struct ImportCardGrid: View {
    let cells: [ImportCellUi]
    let width: CGFloat

    private let side = 5
    private let gap: CGFloat = 2

    var body: some View {
        let cellSide = (width - gap * CGFloat(side - 1)) / CGFloat(side)
        Grid(horizontalSpacing: gap, verticalSpacing: gap) {
            ForEach(0..<side, id: \.self) { row in
                GridRow {
                    ForEach(0..<side, id: \.self) { column in
                        if row * side + column < cells.count {
                            ImportCellView(cell: cells[row * side + column]).frame(width: cellSide, height: cellSide)
                        }
                    }
                }
            }
        }
        .accessibilityHidden(true)
    }
}

private struct ImportCellView: View {
    let cell: ImportCellUi

    private var flagged: Bool { cell.readFlag == .check || !cell.invalid.isEmpty }

    var body: some View {
        ZStack(alignment: .topTrailing) {
            Group {
                if cell.isFree {
                    Text("import_cell_free_marker")
                } else if cell.readFlag == .unreadable {
                    Text("import_cell_unreadable_marker").bold().foregroundStyle(BingleColors.error)
                } else if cell.readFlag == .missing {
                    Text("editor_cell_missing_marker").bold().foregroundStyle(BingleColors.error)
                } else {
                    Text(verbatim: cell.text).monospacedDigit()
                }
            }
            .font(.caption)
            .lineLimit(1)
            .minimumScaleFactor(0.6)
            .padding(.horizontal, 1)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            if flagged {
                Text("editor_cell_marker")
                    .font(.system(size: 8, weight: .bold))
                    .foregroundStyle(BingleColors.error)
                    .padding(.trailing, 2)
            }
        }
        .background(cell.isFree ? BingleColors.freeCellBackground : BingleColors.cellBackground, in: RoundedRectangle(cornerRadius: 3))
        .overlay(RoundedRectangle(cornerRadius: 3).strokeBorder(flagged ? BingleColors.error : BingleColors.cellBorder, lineWidth: flagged ? 2 : 1))
    }
}

/// A flag in words, as the emphasized `BingleTag`, for text that is not a catalog key.
private struct FlagTag: View {
    let text: String

    var body: some View {
        Text(verbatim: text)
            .font(.caption.weight(.medium))
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(BingleColors.emphasizedTagBackground, in: RoundedRectangle(cornerRadius: 6))
    }
}

/// Tags in rows, wrapping to the width given.
private struct TagFlow: Layout {
    var spacing: CGFloat = 6

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let rows = arrange(subviews, width: proposal.width ?? .infinity)
        return CGSize(width: rows.map(\.width).max() ?? 0, height: rows.last.map { $0.y + $0.height } ?? 0)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        for row in arrange(subviews, width: bounds.width) {
            var x = bounds.minX
            for index in row.indices {
                let size = subviews[index].sizeThatFits(.unspecified)
                subviews[index].place(at: CGPoint(x: x, y: bounds.minY + row.y), proposal: ProposedViewSize(size))
                x += size.width + spacing
            }
        }
    }

    private struct Row {
        var indices: [Int] = []
        var width: CGFloat = 0
        var height: CGFloat = 0
        var y: CGFloat = 0
    }

    private func arrange(_ subviews: Subviews, width: CGFloat) -> [Row] {
        var rows: [Row] = [Row()]
        for (index, subview) in subviews.enumerated() {
            let size = subview.sizeThatFits(.unspecified)
            if !rows[rows.count - 1].indices.isEmpty, rows[rows.count - 1].width + spacing + size.width > width {
                let last = rows[rows.count - 1]
                rows.append(Row(y: last.y + last.height + spacing))
            }
            var row = rows[rows.count - 1]
            row.width += (row.indices.isEmpty ? 0 : spacing) + size.width
            row.height = max(row.height, size.height)
            row.indices.append(index)
            rows[rows.count - 1] = row
        }
        return rows
    }
}

/// The review's words for a Card (AC-25, AC-26, AC-46).
enum ImportText {
    /// "Card 3", or its label (spec 014 AC-9).
    static func name(_ card: ImportCardUi, lucky: Bool) -> String {
        BingleText.cardTitle(label: card.label, number: card.number, lucky: lucky)
    }

    /// "Page 2, card 3".
    static func place(_ card: ImportCardUi) -> String {
        String(localized: "import_card_place \(card.page) \(card.positionOnPage)")
    }

    /// The Card's flags in words, so nothing relies on the grid's marks or color.
    static func flagWords(_ card: ImportCardUi) -> [String] {
        var words: [String] = []
        if card.checkCount > 0 { words.append(String(localized: "import_flag_check \(card.checkCount)")) }
        if card.unreadableCount > 0 { words.append(String(localized: "import_flag_unreadable \(card.unreadableCount)")) }
        if card.missingCount > 0 { words.append(String(localized: "import_flag_missing \(card.missingCount)")) }
        if card.invalidCount > 0 { words.append(String(localized: "import_flag_invalid \(card.invalidCount)")) }
        if card.isInGame { words.append(String(localized: "import_flag_in_game")) }
        if card.isFoundTwice { words.append(String(localized: "import_flag_found_twice")) }
        // Saved as a Draft (AC-37).
        if card.isIncomplete { words.append(String(localized: "card_badge_incomplete")) }
        return words
    }

    /// What VoiceOver says (AC-46): "0158077, regular, Page 1, card 2, 2 cells to check".
    static func description(_ card: ImportCardUi, lucky: Bool) -> String {
        var parts = [name(card, lucky: lucky), String(localized: lucky ? "import_kind_lucky" : "import_kind_regular")]
        if let pattern = card.luckyPatternName {
            parts.append(String(localized: "editor_lucky_pattern_description \(pattern)"))
        }
        parts.append(place(card))
        parts.append(contentsOf: flagWords(card))
        return parts.joined(separator: ", ")
    }
}

// Previews.

private func previewCard(_ key: Int32, label: String?, flags: [Int: ImportFlag] = [:], inGame: Bool = false, pattern: String? = nil) -> ImportCardUi {
    let numbers = [4, 22, 41, 56, 75, 7, 27, 45, 46, 70, 8, 19, 0, 60, 68, 6, 24, 33, 54, 62, 12, 23, 42, 50, 69]
    let cells = numbers.enumerated().map { index, number in
        let flag = flags[index]
        return ImportCellUi(
            text: index == 12 || flag == .unreadable || flag == .missing ? "" : String(number),
            isFree: index == 12,
            readFlag: flag,
            invalid: []
        )
    }
    return ImportCardUi(
        key: key, label: label, number: key, page: 1, positionOnPage: key, cells: cells, luckyPatternName: pattern,
        isInGame: inGame, isFoundTwice: false, isIncomplete: flags.values.contains(.missing) || flags.values.contains(.unreadable)
    )
}

func previewReview(dialog: ImportDialog? = nil) -> ImportUiStateReview {
    ImportUiStateReview(
        summary: ImportSummaryUi(regular: 2, lucky: 1, toCheck: 2, incomplete: 1),
        regular: [
            previewCard(1, label: "0125765", flags: [3: .check, 9: .unreadable]),
            previewCard(2, label: "0125766", inGame: true),
        ],
        lucky: [previewCard(3, label: nil, pattern: "+")],
        dialog: dialog,
        isSaving: false,
        saveFailed: false
    )
}

#Preview("Row with flags") {
    List {
        ImportCardRow(card: previewCard(1, label: "0125765", flags: [3: .check, 9: .unreadable, 20: .missing], inGame: true), lucky: false, region: nil, send: { _ in }, onOpen: {})
    }
}

#Preview("Grid") {
    ImportCardGrid(cells: previewCard(1, label: nil, flags: [0: .check, 6: .unreadable, 18: .missing]).cells, width: 160).padding()
}
