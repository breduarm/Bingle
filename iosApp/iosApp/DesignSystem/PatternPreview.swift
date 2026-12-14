import SwiftUI

/// A Pattern's shape on a small 5×5 grid: filled squares for the cells in it (the picker and the library).
struct PatternPreview: View {
    let cells: Set<Int32>

    var body: some View {
        Grid(horizontalSpacing: 1, verticalSpacing: 1) {
            ForEach(0..<5, id: \.self) { row in
                GridRow {
                    ForEach(0..<5, id: \.self) { column in
                        Rectangle()
                            .fill(cells.contains(Int32(row * 5 + column)) ? Color.accentColor : BingleColors.cellBackground)
                            .frame(width: 10, height: 10)
                            .overlay(Rectangle().stroke(BingleColors.cellBorder, lineWidth: 1))
                    }
                }
            }
        }
    }
}
