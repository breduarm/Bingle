import SwiftUI
import Shared

/// What the picker does with a tap. Play, setup step 3 and Game detail each send their own events (spec 012).
struct PatternPickerActions {
    let onToggle: (String) -> Void
    let onConfirm: () -> Void
    /// A Pattern drawn with "New pattern" was saved; it comes back selected (spec 005 AC-28).
    let onCreated: (String) -> Void

    static func play(_ send: @escaping (PlayEvent) -> Void) -> PatternPickerActions {
        PatternPickerActions(
            onToggle: { send(PlayEventTogglePattern(patternId: $0)) },
            onConfirm: { send(PlayEventConfirmPicker.shared) },
            onCreated: { send(PlayEventPatternCreated(patternId: $0)) }
        )
    }

    static func gamePatterns(_ send: @escaping (GamePatternsEvent) -> Void) -> PatternPickerActions {
        PatternPickerActions(
            onToggle: { send(GamePatternsEventTogglePattern(patternId: $0)) },
            onConfirm: { send(GamePatternsEventConfirmPicker.shared) },
            onCreated: { send(GamePatternsEventPatternCreated(patternId: $0)) }
        )
    }
}

/// The picker as a sheet with its own title and Cancel: Play (spec 003 AC-4 to AC-9) and Game detail's "Change"
/// (spec 012 AC-20).
struct PatternPickerView: View {
    let picker: PatternPickerUi
    let actions: PatternPickerActions
    let onDismiss: () -> Void
    var confirmLabel: LocalizedStringKey = "picker_confirm"
    /// Already localized, so VoiceOver can announce it.
    var errorMessage: String?

    var body: some View {
        NavigationStack {
            PatternPickerList(picker: picker, actions: actions, confirmLabel: confirmLabel, errorMessage: errorMessage)
                .navigationTitle(Text("picker_title"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("action_cancel", action: onDismiss)
                    }
                }
        }
        // While a selection saves (`canCreate` is off), a swipe can't hide the sheet the save will close.
        .interactiveDismissDisabled(!picker.canCreate)
    }
}

/// Choose one or more active Patterns, or draw a new one (spec 005 AC-28). `header` sits above the options,
/// as the step indicator does on setup step 3.
struct PatternPickerList<Header: View>: View {
    let picker: PatternPickerUi
    let actions: PatternPickerActions
    let confirmLabel: LocalizedStringKey
    let errorMessage: String?
    @ViewBuilder let header: () -> Header
    /// The editor covers the picker, so the picker and its selection stay underneath (AC-28).
    @State private var isCreatingPattern = false

    var body: some View {
        List {
            header()
            Section {
                ForEach(picker.options, id: \.id) { option in
                    PatternOptionRow(option: option) { actions.onToggle(option.id) }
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
        .safeAreaInset(edge: .bottom) {
            VStack(spacing: 8) {
                // A failed save keeps the selection; the next confirm clears this.
                if let errorMessage {
                    Text(verbatim: errorMessage)
                        .font(.subheadline)
                        .foregroundStyle(BingleColors.error)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                Button(action: actions.onConfirm) {
                    Text(confirmLabel).frame(maxWidth: .infinity, minHeight: 48)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                .disabled(!picker.canConfirm)
            }
            .padding()
            .background(.bar)
        }
        // VoiceOver hears a failed save (Android uses a live region).
        .onChange(of: errorMessage) { _, message in
            if let message { AccessibilityNotification.Announcement(message).post() }
        }
        .fullScreenCover(isPresented: $isCreatingPattern) {
            NavigationStack {
                PatternEditorView(
                    patternId: nil,
                    onSaved: { patternId in
                        isCreatingPattern = false
                        actions.onCreated(patternId)
                    },
                    onClose: { isCreatingPattern = false }
                )
            }
        }
    }
}

extension PatternPickerList where Header == EmptyView {
    init(picker: PatternPickerUi, actions: PatternPickerActions, confirmLabel: LocalizedStringKey, errorMessage: String?) {
        self.init(picker: picker, actions: actions, confirmLabel: confirmLabel, errorMessage: errorMessage) { EmptyView() }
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
