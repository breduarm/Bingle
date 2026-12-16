import SwiftUI
import Shared

/// A Card in Play: read-only, because Cells are marked only by Calls. Its won Cells glow gold (spec 013 AC-17): every
/// shape it won, or only `winningCells` when given (the Bingo! dialog shows each win's own shape).
struct PlayCardGridView: View {
    let card: PlayCardUi
    var winningCells: Set<Int32>?
    /// The small Card of Play's Cards row (spec 010 AC-14).
    var compact = false

    var body: some View {
        ReadOnlyCardGridView(
            cells: card.cells.map {
                GridCell(number: $0.number?.int32Value, isFree: $0.isFree, isMarked: $0.isMarked, column: $0.column, row: $0.row)
            },
            description: String(localized: "play_card_description \(PlayText.cardTitle(card))"),
            winningCells: winningCells ?? Set(card.wonCells.map { $0.int32Value }),
            compact: compact,
            winStyle: .glow
        )
    }
}
