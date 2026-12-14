import SwiftUI
import Shared

/// Choose one or more active Patterns (spec 003 AC-4 to AC-9), or draw a new one (spec 005 AC-28).
struct PatternPickerView: View {
    let picker: PatternPickerUi
    let send: (PlayEvent) -> Void
    /// The editor covers the sheet, so the picker and its selection stay underneath (AC-28).
    @State private var isCreatingPattern = false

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
                Section {
                    Button("picker_new_pattern") { isCreatingPattern = true }
                        .frame(minHeight: 48)
                        .disabled(!picker.canCreate)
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
        .fullScreenCover(isPresented: $isCreatingPattern) {
            NavigationStack {
                PatternEditorView(
                    patternId: nil,
                    // Back to the picker with the new Pattern selected (AC-28).
                    onSaved: { patternId in
                        isCreatingPattern = false
                        send(PlayEventPatternCreated(patternId: patternId))
                    },
                    onClose: { isCreatingPattern = false }
                )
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
                Text(verbatim: BingleText.patternName(option.name)).font(.headline)
                Spacer()
                if option.isWon {
                    BingleTextTag(text: String(localized: "play_pattern_won"), emphasized: true)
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
