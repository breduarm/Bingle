import SwiftUI
import Shared

/// What the picker does with a tap. Play, setup step 3 and Game detail each send their own events (spec 012).
/// `onConfirm` is used only where taps are not saved at once: setup step 3 (spec 013 AC-8).
struct PatternPickerActions {
    let onToggle: (String) -> Void
    var onConfirm: () -> Void = {}
    /// A Pattern drawn with "New pattern" was saved; it comes back selected (spec 005 AC-28).
    let onCreated: (String) -> Void

    static func play(_ send: @escaping (PlayEvent) -> Void) -> PatternPickerActions {
        PatternPickerActions(
            onToggle: { send(PlayEventTogglePattern(patternId: $0)) },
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

/// The picker as a sheet with its own title and Close: Play (spec 003 AC-4 to AC-9) and Game detail's "Change"
/// (spec 012 AC-20). Each tap is saved at once, so there is no confirm (spec 013 AC-1, AC-2).
struct PatternPickerView: View {
    let picker: PatternPickerUi
    let actions: PatternPickerActions
    let onDismiss: () -> Void
    /// Already localized, so VoiceOver can announce it.
    var errorMessage: String?
    /// A win a tap just made (spec 013 AC-4). Shown from inside the sheet, so it covers the sheet at once and the
    /// sheet is still there after "Keep playing". The screen under the sheet must not present it too.
    var bingo: BingoUi?
    var onDismissBingo: () -> Void = {}

    var body: some View {
        NavigationStack {
            PatternPickerList(picker: picker, actions: actions, confirmLabel: "picker_confirm", errorMessage: errorMessage)
                .navigationTitle(Text("picker_title"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("action_close", action: onDismiss)
                    }
                }
        }
        .fullScreenCover(isPresented: Binding(get: { bingo != nil }, set: { _ in })) {
            if let bingo {
                BingoView(bingo: bingo, onDismiss: onDismissBingo)
            }
        }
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
            // Spec 014 AC-15: the Game's lucky Patterns under a visible heading; hidden when it has none.
            if !picker.luckyOptions.isEmpty {
                Section("card_tag_lucky") {
                    ForEach(picker.luckyOptions, id: \.id) { option in
                        PatternOptionRow(option: option) { actions.onToggle(option.id) }
                    }
                }
            }
            Section {
                Button("picker_new_pattern") { isCreatingPattern = true }
                    .frame(minHeight: 48)
                    .disabled(!picker.canCreate)
            }
        }
        .safeAreaInset(edge: .bottom) {
            if errorMessage != nil || picker.needsOneHint || !picker.savesOnTap {
                VStack(spacing: 8) {
                    // A failed save; the next tap or confirm clears this.
                    if let errorMessage {
                        Text(verbatim: errorMessage)
                            .font(.subheadline)
                            .foregroundStyle(BingleColors.error)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    // Spec 013 AC-3: the only selected Pattern stays; say why the tap did nothing.
                    if picker.needsOneHint {
                        Text("picker_needs_one")
                            .font(.subheadline)
                            .foregroundStyle(BingleColors.error)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    // Setup step 3 only: elsewhere each tap is saved (spec 013 AC-1, AC-8).
                    if !picker.savesOnTap {
                        Button(action: actions.onConfirm) {
                            Text(confirmLabel).frame(maxWidth: .infinity, minHeight: 48)
                        }
                        .buttonStyle(.borderedProminent)
                        .controlSize(.large)
                        .disabled(!picker.canConfirm)
                    }
                }
                .padding()
                .background(.bar)
            }
        }
        // VoiceOver hears a failed save and the "at least one" hint (Android uses a live region).
        .onChange(of: errorMessage) { _, message in
            if let message { AccessibilityNotification.Announcement(message).post() }
        }
        .onChange(of: picker.needsOneHint) { _, shown in
            if shown { AccessibilityNotification.Announcement(String(localized: "picker_needs_one")).post() }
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
