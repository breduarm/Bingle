import SwiftUI
import Shared

/// Choose one or more active Patterns (spec 003 AC-4 to AC-9). "New pattern" arrives with spec 005.
struct PatternPickerView: View {
    let picker: PatternPickerUi
    let send: (PlayEvent) -> Void

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(picker.options, id: \.id) { option in
                        PatternOptionRow(option: option) { send(PlayEventTogglePattern(patternId: option.id)) }
                    }
                } footer: {
                    Text("picker_body")
                }
            }
            .navigationTitle(Text("picker_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("action_cancel") { send(PlayEventDismissPicker.shared) }
                }
            }
            .safeAreaInset(edge: .bottom) {
                Button {
                    send(PlayEventConfirmPicker.shared)
                } label: {
                    Text("picker_confirm").frame(maxWidth: .infinity, minHeight: 48)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .disabled(!picker.canConfirm)
                .padding()
                .background(.bar)
            }
        }
    }
}

private struct PatternOptionRow: View {
    let option: PatternOptionUi
    let toggle: () -> Void

    var body: some View {
        Button(action: toggle) {
            HStack(spacing: 16) {
                Image(systemName: option.isSelected ? "checkmark.circle.fill" : "circle")
                    .font(.title2)
                    .foregroundStyle(option.isSelected ? Color.accentColor : Color.secondary)
                    .accessibilityHidden(true)
                PatternPreview(cells: Set(option.preview.map { $0.int32Value }))
                    .accessibilityHidden(true)
                Text(verbatim: PlayText.patternName(option.name)).font(.headline)
                Spacer()
                if option.isWon {
                    PlayTag(text: String(localized: "play_pattern_won"), emphasized: true)
                }
            }
            .frame(minHeight: 48)
            .contentShape(Rectangle())
        }
        .foregroundStyle(.primary)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(option.isSelected ? .isSelected : [])
    }
}

/// The shape on a small 5×5 grid: filled squares for the cells in it.
private struct PatternPreview: View {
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

/// A small text tag for text that is not a catalog key (a Call, a won Pattern).
struct PlayTag: View {
    let text: String
    var emphasized = false

    var body: some View {
        Text(verbatim: text)
            .font(.caption.weight(.medium))
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(emphasized ? BingleColors.wonTagBackground : BingleColors.tagBackground, in: RoundedRectangle(cornerRadius: 6))
    }
}
