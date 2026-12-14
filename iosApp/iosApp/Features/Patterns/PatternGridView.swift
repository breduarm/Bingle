import SwiftUI
import Shared

/// The editor's 5×5 grid under B I N G O (spec 005 AC-8, AC-9). One tap toggles a Cell. A selected Cell is
/// filled and shows a check, so the state never relies on color alone; VoiceOver reads it as selected.
struct PatternGridView: View {
    let cells: [PatternCellUi]
    let onToggle: (Int32) -> Void

    private let side = 5

    var body: some View {
        Grid(horizontalSpacing: 4, verticalSpacing: 4) {
            GridRow {
                // The headers are read as part of each Cell's label, so they are hidden from VoiceOver.
                ForEach(0..<side, id: \.self) { column in
                    Text(verbatim: cells[column].column.name)
                        .font(.title3.bold())
                        .frame(maxWidth: .infinity)
                        .accessibilityHidden(true)
                }
            }
            ForEach(0..<side, id: \.self) { row in
                GridRow {
                    ForEach(0..<side, id: \.self) { column in
                        PatternCellView(cell: cells[row * side + column], onToggle: onToggle)
                    }
                }
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Text("pattern_grid_description"))
    }
}

private struct PatternCellView: View {
    let cell: PatternCellUi
    let onToggle: (Int32) -> Void

    var body: some View {
        Button {
            onToggle(cell.index)
        } label: {
            VStack(spacing: 2) {
                if cell.isCenter {
                    Text("pattern_editor_free").font(.caption.bold())
                }
                if cell.isSelected {
                    Image(systemName: "checkmark").font(.headline)
                }
            }
            .foregroundStyle(cell.isSelected ? BingleColors.onDauber : Color.primary)
            .frame(minWidth: 48, maxWidth: .infinity, minHeight: 48, maxHeight: .infinity)
            .aspectRatio(1, contentMode: .fit)
            .background(cell.isSelected ? BingleColors.dauber : BingleColors.cellBackground, in: RoundedRectangle(cornerRadius: 6))
            .overlay(
                RoundedRectangle(cornerRadius: 6)
                    .strokeBorder(cell.isSelected ? BingleColors.dauber : BingleColors.cellBorder, lineWidth: cell.isSelected ? 3 : 1)
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(cell.isCenter ? Text("pattern_cell_free_description") : Text("pattern_cell_description \(cell.column.name) \(cell.row)"))
        .accessibilityAddTraits(cell.isSelected ? .isSelected : [])
    }
}
