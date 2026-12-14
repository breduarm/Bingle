import SwiftUI
import Shared

/// A Card in Play: read-only, because Cells are marked only by Calls. A marked Cell gets a filled dauber
/// circle, not only a color; Cells of a won shape get a thick outline.
struct PlayCardGridView: View {
    let card: PlayCardUi
    var winningCells: Set<Int32> = []

    private let side = 5

    var body: some View {
        Grid(horizontalSpacing: 4, verticalSpacing: 4) {
            GridRow {
                ForEach(0..<side, id: \.self) { column in
                    Text(verbatim: card.cells[column].column)
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .accessibilityHidden(true)
                }
            }
            ForEach(0..<side, id: \.self) { row in
                GridRow {
                    ForEach(0..<side, id: \.self) { column in
                        let index = row * side + column
                        PlayCellView(cell: card.cells[index], isWinning: winningCells.contains(Int32(index)))
                    }
                }
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Text("play_card_description \(PlayText.cardTitle(card))"))
    }
}

private struct PlayCellView: View {
    let cell: PlayCellUi
    let isWinning: Bool

    private var valueText: String {
        cell.isFree ? String(localized: "editor_cell_free") : cell.number.map { "\($0.int32Value)" } ?? ""
    }

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 6)
                .fill(cell.isFree ? BingleColors.freeCellBackground : BingleColors.cellBackground)
            if cell.isMarked {
                Circle().fill(BingleColors.dauber).padding(3)
            }
            Group {
                if cell.isFree {
                    Text("editor_cell_free").font(.caption2.bold())
                } else {
                    Text(verbatim: valueText).font(.headline.monospacedDigit())
                        .fontWeight(cell.isMarked ? .bold : .regular)
                }
            }
            .foregroundStyle(cell.isMarked ? BingleColors.onDauber : Color.primary)
            .minimumScaleFactor(0.6)
            .lineLimit(1)
        }
        .aspectRatio(1, contentMode: .fit)
        .overlay(
            RoundedRectangle(cornerRadius: 6)
                .stroke(isWinning ? BingleColors.focus : BingleColors.cellBorder, lineWidth: isWinning ? 3 : 1)
        )
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(description)
    }

    /// "B, row 2, 7, marked" (spec 003 UX notes).
    private var description: Text {
        let base = String(localized: "editor_cell_description \(cell.column) \(cell.row) \(valueText)")
        var parts = [base, String(localized: cell.isMarked ? "play_cell_marked" : "play_cell_not_marked")]
        if isWinning { parts.append(String(localized: "play_cell_winning")) }
        return Text(verbatim: parts.joined(separator: ", "))
    }
}
