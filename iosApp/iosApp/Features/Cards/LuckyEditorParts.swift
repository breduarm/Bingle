import SwiftUI
import Shared

/// The lucky Pattern choice above the grid (spec 014 AC-7a to AC-7c): the chosen Pattern, or "None", opening a sheet of
/// the lucky Patterns with their previews. With one chosen, a hint says typing follows its Cells.
struct LuckyPatternChoice: View {
    let state: CardEditorUiState
    let send: (CardEditorEvent) -> Void
    @State private var isSheetShown = false

    private var chosenName: String {
        state.chosenPattern?.name ?? String(localized: "editor_lucky_pattern_none")
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 16) {
                Text("editor_lucky_pattern_label").font(.subheadline.weight(.semibold))
                Button { isSheetShown = true } label: {
                    HStack {
                        Text(verbatim: chosenName).lineLimit(1)
                        Spacer(minLength: 8)
                        Image(systemName: "chevron.up.chevron.down").accessibilityHidden(true)
                    }
                    .frame(maxWidth: .infinity, minHeight: 44)
                }
                .buttonStyle(.bordered)
                // Read as "Pattern: +", not the bare name apart from its label.
                .accessibilityLabel(Text("editor_lucky_pattern_description \(chosenName)"))
                .disabled(state.isSaving)
            }
            if state.chosenPattern != nil {
                Text("editor_lucky_pattern_hint")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
        .sheet(isPresented: $isSheetShown) {
            LuckyPatternSheet(patterns: state.luckyPatterns, chosenId: state.chosenPatternId) { id in
                isSheetShown = false
                send(CardEditorEventChoosePattern(id: id))
            }
        }
    }
}

private struct LuckyPatternSheet: View {
    let patterns: [LuckyPatternUi]
    let chosenId: String?
    let onChoose: (String?) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                choiceRow(selected: chosenId == nil, action: { onChoose(nil) }) {
                    Text("editor_lucky_pattern_none")
                }
                ForEach(patterns, id: \.id) { pattern in
                    choiceRow(selected: pattern.id == chosenId, action: { onChoose(pattern.id) }) {
                        PatternPreview(cells: Set(pattern.shape.map { $0.int32Value }))
                            .accessibilityHidden(true)
                        Text(verbatim: pattern.name)
                        Spacer(minLength: 8)
                        if pattern.isBuiltIn {
                            BingleTag(text: "patterns_tag_builtin")
                        }
                    }
                }
            }
            .navigationTitle("editor_lucky_pattern_choose")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("action_close") { dismiss() }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }

    private func choiceRow(selected: Bool, action: @escaping () -> Void, @ViewBuilder label: () -> some View) -> some View {
        Button(action: action) {
            HStack(spacing: 16) {
                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                    .foregroundStyle(selected ? Color.accentColor : .secondary)
                    .accessibilityHidden(true)
                label()
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .foregroundStyle(.primary)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

/// The shape the numbers make, with its lucky Pattern's name or "New pattern", live as Cells change (spec 014 AC-7).
struct LuckyShapePreview: View {
    let state: CardEditorUiState

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("editor_lucky_shape_label").font(.subheadline.weight(.semibold))
            if state.luckyShape.isEmpty {
                Text("editor_lucky_shape_empty")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            } else {
                HStack(spacing: 16) {
                    PatternPreview(cells: Set(state.luckyShape.map { $0.int32Value }))
                        .accessibilityHidden(true)
                    Text(verbatim: state.luckyShapeName ?? String(localized: "editor_lucky_shape_new"))
                        .font(.headline)
                }
            }
        }
        .accessibilityElement(children: .combine)
    }
}

/// Spec 014 AC-12: names the new lucky Pattern; the Card and the Pattern are saved together once it is named.
/// A sheet rather than an alert: it stays open when a name is refused, and says why under the field.
struct NameLuckyPatternPrompt: ViewModifier {
    let dialog: EditorDialog?
    /// While the Card is being saved the ViewModel ignores every event, so the sheet can't be swiped away or edited.
    let isSaving: Bool
    let send: (CardEditorEvent) -> Void
    /// Follows `dialog`, but waits for an alert to finish closing first: "Save anyway" on the duplicate warning can lead
    /// straight here, and SwiftUI can drop a sheet presented in the same update that dismisses an alert.
    @State private var isShown = false

    private enum Shown: Equatable { case none, prompt, other }

    private var prompt: EditorDialogNameLuckyPattern? {
        guard let dialog, case .nameLuckyPattern(let prompt) = onEnum(of: dialog) else { return nil }
        return prompt
    }

    private var shown: Shown {
        if prompt != nil { return .prompt }
        return dialog == nil ? .none : .other
    }

    func body(content: Content) -> some View {
        content
            .sheet(
                // A swipe down is "Keep editing".
                isPresented: Binding(get: { isShown }, set: { if !$0, prompt != nil { send(CardEditorEventKeepEditing.shared) } })
            ) {
                if let prompt {
                    NameLuckyPatternSheet(
                        name: prompt.name,
                        problem: prompt.problem,
                        isSaving: isSaving,
                        onNameChange: { send(CardEditorEventPatternNameChanged(name: $0)) },
                        onConfirm: { send(CardEditorEventConfirmPatternName.shared) },
                        onDismiss: { send(CardEditorEventKeepEditing.shared) }
                    )
                }
            }
            .onChange(of: shown, initial: true) { old, new in
                guard new == .prompt else {
                    isShown = false
                    return
                }
                guard old == .other else {
                    isShown = true
                    return
                }
                Task { @MainActor in
                    try? await Task.sleep(for: .milliseconds(400))
                    if shown == .prompt { isShown = true }
                }
            }
    }
}

/// Names a new lucky Pattern (spec 014 AC-12), from the Card editor or an import's review (spec 006 AC-31).
struct NameLuckyPatternSheet: View {
    let name: String
    let problem: PatternNameProblem?
    let isSaving: Bool
    let onNameChange: (String) -> Void
    let onConfirm: () -> Void
    let onDismiss: () -> Void
    var dismissLabel: LocalizedStringKey = "action_keep_editing"
    /// Filled from the prompt once; after that it leads, and every change is sent (as in the Pattern editor). It can't
    /// fall behind the ViewModel: the field is disabled while a save would make the ViewModel ignore a change.
    @State private var nameText = ""
    @FocusState private var nameFocused: Bool

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("pattern_editor_name_placeholder", text: $nameText)
                        .onAppear {
                            nameText = name
                            nameFocused = true
                        }
                        .onChange(of: nameText) { if nameText != name { onNameChange(nameText) } }
                        .focused($nameFocused)
                        .submitLabel(.done)
                        .onSubmit(onConfirm)
                        .textInputAutocapitalization(.sentences)
                        .accessibilityLabel(Text("pattern_editor_name_label"))
                        .disabled(isSaving)
                } header: {
                    Text("editor_name_pattern_body").textCase(nil)
                } footer: {
                    if let problem {
                        Text(BingleText.patternNameProblem(problem, maxLength: PatternRules.shared.NAME_MAX_LENGTH))
                            .foregroundStyle(BingleColors.error)
                    }
                }
            }
            .navigationTitle("editor_name_pattern_title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(dismissLabel, action: onDismiss)
                        .disabled(isSaving)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("action_save", action: onConfirm)
                        .disabled(isSaving)
                }
            }
        }
        .presentationDetents([.medium, .large])
        .interactiveDismissDisabled(isSaving)
        // VoiceOver hears why the name was refused (Android's field is an error field).
        .onChange(of: problem) { _, problem in
            guard let problem else { return }
            let text = String(localized: BingleText.patternNameProblemResource(problem, maxLength: PatternRules.shared.NAME_MAX_LENGTH))
            AccessibilityNotification.Announcement(text).post()
        }
    }
}
