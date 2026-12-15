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
    /// The small Card of Play's Cards row (spec 010 AC-14): no letter header, tighter gaps and smaller
    /// numbers, still at its true 5×5 shape.
    var compact = false

    private let side = 5

    var body: some View {
        let gap: CGFloat = compact ? 2 : 4
        Grid(horizontalSpacing: gap, verticalSpacing: gap) {
            if !compact {
                GridRow {
                    ForEach(0..<side, id: \.self) { column in
                        Text(verbatim: cells[column].column)
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .accessibilityHidden(true)
                    }
                }
            }
            ForEach(0..<side, id: \.self) { row in
                GridRow {
                    ForEach(0..<side, id: \.self) { column in
                        let index = row * side + column
                        GridCellView(cell: cells[index], isWinning: winningCells.contains(Int32(index)), compact: compact)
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
    let compact: Bool

    private var cornerRadius: CGFloat { compact ? 3 : 6 }

    /// A compact Card keeps its size on every device (spec 010 AC-14), so its text does not grow with
    /// Dynamic Type, which would truncate it: a fixed size that fits two digits. VoiceOver reads each Cell.
    private static let compactFont = Font.system(size: 11).monospacedDigit()

    private var valueText: String {
        cell.isFree ? String(localized: "editor_cell_free") : cell.number.map { "\($0)" } ?? ""
    }

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: cornerRadius)
                .fill(cell.isFree ? BingleColors.freeCellBackground : BingleColors.cellBackground)
            if cell.isMarked {
                Circle().fill(BingleColors.dauber).padding(compact ? 1 : 3)
            }
            Group {
                if cell.isFree {
                    // "FREE" does not fit a compact Cell, about 17pt wide: a star there. VoiceOver still says FREE.
                    if compact { Text("editor_cell_free_symbol").font(Self.compactFont) } else { Text("editor_cell_free").font(.caption2.bold()) }
                } else {
                    Text(verbatim: valueText).font(compact ? Self.compactFont : Font.headline.monospacedDigit())
                        .fontWeight(cell.isMarked ? .bold : .regular)
                }
            }
            .foregroundStyle(cell.isMarked ? BingleColors.onDauber : Color.primary)
            .minimumScaleFactor(0.6)
            .lineLimit(1)
        }
        .aspectRatio(1, contentMode: .fit)
        .overlay(
            RoundedRectangle(cornerRadius: cornerRadius)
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
