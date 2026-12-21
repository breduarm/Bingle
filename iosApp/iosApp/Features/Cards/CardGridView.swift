import SwiftUI
import Shared

/// The 5×5 grid under B I N G O. A flagged or missing Cell shows a "!" marker as well as an error
/// border, and FREE shows the word, so no state relies on color alone. In an import, a number to check is marked
/// the same way, and print that couldn't be read shows "✕" (spec 006 AC-26).
struct CardGridView: View {
    let cells: [CellUi]
    let send: (CardEditorEvent) -> Void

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
                        let index = row * side + column
                        CardCellView(cell: cells[index], index: index, send: send)
                            .id(index) // the editor scrolls the focused Cell into view
                    }
                }
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Text("editor_grid_description"))
    }
}

private struct CardCellView: View {
    let cell: CellUi
    let index: Int
    let send: (CardEditorEvent) -> Void

    private var isOutOfRange: Bool { cell.flags.contains(.outOfRange) }
    private var isDuplicate: Bool { cell.flags.contains(.duplicate) }
    /// A Missing Cell (spec 006 AC-29) needs a number or FREE before the Card can be saved: pointed out like a flag.
    private var needsAttention: Bool { isOutOfRange || isDuplicate || cell.isMissing || cell.readFlag == .check }

    var body: some View {
        Button {
            send(CardEditorEventCellTapped(index: Int32(index)))
        } label: {
            ZStack(alignment: .topTrailing) {
                Group {
                    if cell.isFree {
                        Text("editor_cell_free").font(.caption.bold())
                    } else if cell.isMissing {
                        Text(cell.readFlag == .unreadable ? "import_cell_unreadable_marker" : "editor_cell_missing_marker")
                            .font(.title3)
                            .foregroundStyle(BingleColors.error)
                    } else {
                        Text(verbatim: cell.text).font(.title3.monospacedDigit())
                    }
                }
                // A Cell can be as small as 48pt; with large text the content shrinks to fit instead of truncating.
                .lineLimit(1)
                .minimumScaleFactor(0.5)
                .padding(.horizontal, 2)
                .frame(minWidth: 48, maxWidth: .infinity, minHeight: 48, maxHeight: .infinity)
                // A Cell of the chosen lucky Pattern (spec 014 AC-7b): tinted, with a dot, and said by VoiceOver,
                // so not by color alone.
                if cell.isInRoute {
                    Text("editor_cell_route_marker")
                        .font(.caption.bold())
                        .foregroundStyle(BingleColors.focus)
                        .padding(4)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
                        .accessibilityHidden(true)
                }
                if needsAttention {
                    Text("editor_cell_marker")
                        .font(.caption.bold())
                        .foregroundStyle(BingleColors.error)
                        .padding(4)
                }
            }
            .aspectRatio(1, contentMode: .fit)
            .background(background, in: RoundedRectangle(cornerRadius: 6))
            .overlay(RoundedRectangle(cornerRadius: 6).strokeBorder(borderColor, lineWidth: borderWidth))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(verbatim: accessibilityDescription))
        .accessibilityAddTraits(cell.isFocused ? .isSelected : [])
        // Reachable without a long press: VoiceOver's actions rotor (spec 002 UX notes).
        .accessibilityAction(named: Text(cell.isFree ? "editor_make_number" : "editor_make_free")) {
            if cell.isFree {
                send(CardEditorEventMakeNumber(index: Int32(index)))
            } else {
                send(CardEditorEventMakeFree(index: Int32(index)))
            }
        }
    }

    private var background: Color {
        if cell.isFree { return BingleColors.freeCellBackground }
        return cell.isInRoute ? BingleColors.routeCellBackground : BingleColors.cellBackground
    }

    private var borderColor: Color {
        if needsAttention { return BingleColors.error }
        return cell.isFocused ? BingleColors.focus : BingleColors.cellBorder
    }

    private var borderWidth: CGFloat { cell.isFocused || needsAttention ? 3 : 1 }

    /// "B, row 2, 22, out of range 1 to 15" (spec 002 UX notes).
    private var accessibilityDescription: String {
        let value: String
        if cell.isFree {
            value = String(localized: "editor_cell_free")
        } else if cell.isEmpty {
            value = String(localized: "editor_cell_empty")
        } else if cell.isMissing {
            value = String(localized: "editor_cell_missing")
        } else {
            value = cell.text
        }
        var parts = [String(localized: "editor_cell_description \(cell.column.name) \(cell.row) \(value)")]
        if isOutOfRange {
            parts.append(String(localized: "editor_cell_out_of_range \(cell.rangeStart) \(cell.rangeEnd)"))
        }
        if isDuplicate {
            parts.append(String(localized: "editor_cell_duplicate"))
        }
        if cell.isInRoute {
            parts.append(String(localized: "editor_cell_in_pattern"))
        }
        if cell.readFlag == .check {
            parts.append(String(localized: "import_cell_check"))
        } else if cell.readFlag == .unreadable {
            parts.append(String(localized: "import_cell_unreadable"))
        }
        return parts.joined(separator: ", ")
    }
}
