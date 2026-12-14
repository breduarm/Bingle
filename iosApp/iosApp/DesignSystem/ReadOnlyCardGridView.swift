import SwiftUI

/// One Cell of a read-only Card. Features map their own Cell state to it.
struct GridCell {
    /// nil for a FREE or an empty Cell.
    let number: Int32?
    let isFree: Bool
    let isMarked: Bool
    /// The column letter and `row` 1–5, for accessibility ("B, row 2, 7, marked").
    let column: String
    let row: Int32
}

/// A read-only Card, as Play and the Finished game view draw it (spec 004 plan). A marked Cell gets a filled
/// dauber circle, not only a color; Cells of a won shape get a thick outline.
struct ReadOnlyCardGridView: View {
    let cells: [GridCell]
    /// What VoiceOver says for the whole Card, e.g. "Card 2, columns B I N G O".
    let description: String
    var winningCells: Set<Int32> = []

    private let side = 5

    var body: some View {
        Grid(horizontalSpacing: 4, verticalSpacing: 4) {
            GridRow {
                ForEach(0..<side, id: \.self) { column in
                    Text(verbatim: cells[column].column)
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .accessibilityHidden(true)
                }
            }
            ForEach(0..<side, id: \.self) { row in
                GridRow {
                    ForEach(0..<side, id: \.self) { column in
                        let index = row * side + column
                        GridCellView(cell: cells[index], isWinning: winningCells.contains(Int32(index)))
                    }
                }
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Text(verbatim: description))
    }
}

private struct GridCellView: View {
    let cell: GridCell
    let isWinning: Bool

    private var valueText: String {
        cell.isFree ? String(localized: "editor_cell_free") : cell.number.map { "\($0)" } ?? ""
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
