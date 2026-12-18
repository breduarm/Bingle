import SwiftUI
import Shared

/// Pushed from the library, or shown as a full-screen cover from the Pattern picker. Either way the back button
/// is hidden and swipes can't close it, so every way out goes through the leave prompt (AC-18 to AC-21).
struct PatternEditorView: View {
    /// The custom Pattern to edit, or nil for a new one.
    let patternId: String?
    let onSaved: (String) -> Void
    let onClose: () -> Void
    /// Made on first appearance, not in `init`: the picker's cover rebuilds this view on every Play change,
    /// and each `init` would otherwise create (and drop) a shared ViewModel.
    @State private var model: PatternEditorModel?

    var body: some View {
        Group {
            if let model {
                PatternEditorContent(state: model.state, send: model.send)
                    .task { await model.observeState() }
                    .task { await model.observeEffects(onSaved: onSaved, onClose: onClose) }
            } else {
                Color.clear.navigationBarBackButtonHidden(true)
            }
        }
        .onAppear { if model == nil { model = PatternEditorModel(patternId: patternId) } }
    }
}

/// Previewable; it holds only the name field's text and focus.
struct PatternEditorContent: View {
    let state: PatternEditorUiState
    let send: (PatternEditorEvent) -> Void
    /// What the name field shows. It's filled from the shared state once the Pattern has loaded; after that it
    /// leads, and every change is sent. The ViewModel accepts any text, so the two never disagree for long,
    /// and syncing back on each echo would drop letters typed while the echo was on its way.
    @State private var nameText = ""
    @FocusState private var nameFocused: Bool

    var body: some View {
        content
            .navigationTitle(state.isNew ? LocalizedStringKey("pattern_editor_title_new") : LocalizedStringKey("pattern_editor_title_edit"))
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .interactiveDismissDisabled(true)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("action_cancel") { send(PatternEditorEventLeave.shared) }
                        .disabled(state.isSaving)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("action_save") { send(PatternEditorEventSave.shared) }
                        .disabled(!state.canEdit)
                }
            }
            .modifier(PatternEditorDialogs(dialog: state.dialog, send: send))
    }

    @ViewBuilder
    private var content: some View {
        if state.isLoading {
            Color.clear
        } else if state.cells.isEmpty {
            ContentUnavailableView(
                state.error == .notFound ? "pattern_error_not_found" : "pattern_error_load",
                systemImage: "exclamationmark.triangle"
            )
        } else {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    // Not focused on open: the user draws first, then names (UX notes).
                    nameField
                    countRow
                    PatternGridView(cells: state.cells) { index in
                        nameFocused = false
                        send(PatternEditorEventToggleCell(index: index))
                    }
                    if state.needsCell {
                        errorText("pattern_error_needs_cell")
                    }
                    if state.error == .saveFailed {
                        errorText("pattern_error_save")
                    } else if state.error == .deleteFailed {
                        errorText("pattern_error_delete")
                    }
                    if state.canDelete {
                        Button(role: .destructive) { send(PatternEditorEventDelete.shared) } label: {
                            Text("action_delete").frame(minHeight: 48).contentShape(Rectangle())
                        }
                    }
                }
                .padding()
            }
            .disabled(state.isSaving)
        }
    }

    private var nameField: some View {
        VStack(alignment: .leading, spacing: 4) {
            TextField("pattern_editor_name_placeholder", text: $nameText)
                .textFieldStyle(.roundedBorder)
                .onChange(of: state.isLoading, initial: true) { if !state.isLoading { nameText = state.name } }
                .onChange(of: nameText) { if nameText != state.name { send(PatternEditorEventNameChanged(name: nameText)) } }
                .focused($nameFocused)
                .submitLabel(.done)
                .textInputAutocapitalization(.sentences)
                .accessibilityLabel(Text("pattern_editor_name_label"))
            if let problem = state.nameProblem {
                Text(nameProblemText(problem))
                    .font(.footnote)
                    .foregroundStyle(BingleColors.error)
            } else {
                Text("editor_label_counter \(state.nameLength) \(state.maxNameLength)")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityLabel(Text("editor_label_counter_description \(state.nameLength) \(state.maxNameLength)"))
            }
        }
    }

    private func nameProblemText(_ problem: PatternNameProblem) -> LocalizedStringKey {
        switch problem {
        case .empty: return "pattern_error_name_empty"
        case .tooLong: return "pattern_error_name_too_long \(state.maxNameLength)"
        case .taken: return "pattern_error_name_taken"
        }
    }

    /// "9 cells" and Clear (AC-10).
    private var countRow: some View {
        HStack {
            Text("pattern_cell_count \(state.cellCount)").font(.headline)
            Spacer()
            Button { send(PatternEditorEventClear.shared) } label: {
                // Keeps its width, so "Borrar" never splits at the largest text sizes; the count wraps instead (spec 011 AC-16a).
                Text("pattern_editor_clear").fixedSize(horizontal: true, vertical: false)
                    .frame(minHeight: 48).padding(.horizontal, 8).contentShape(Rectangle())
            }
                .buttonStyle(.bordered)
                .disabled(!state.canEdit || state.cellCount == 0)
        }
    }

    private func errorText(_ key: LocalizedStringKey) -> some View {
        Text(key).font(.subheadline).foregroundStyle(BingleColors.error)
    }
}

private struct PatternEditorDialogs: ViewModifier {
    let dialog: PatternEditorDialog?
    let send: (PatternEditorEvent) -> Void

    private enum Kind { case sameShape, leaveSavable, leaveUnsavable, delete }

    private var kind: Kind? {
        guard let dialog else { return nil }
        switch onEnum(of: dialog) {
        case .sameShape: return .sameShape
        case .leaveSavable: return .leaveSavable
        case .leaveUnsavable: return .leaveUnsavable
        case .confirmDelete: return .delete
        // Spec 014: only the lucky Pattern editor reports a taken shape; its screen arrives in PR 4.
        case .shapeTaken: return nil
        }
    }

    private var sameShapeName: String {
        guard let dialog, case .sameShape(let sameShape) = onEnum(of: dialog) else { return "" }
        return BingleText.patternName(sameShape.name)
    }

    private var deleteBody: LocalizedStringKey {
        guard let dialog, case .confirmDelete(let confirm) = onEnum(of: dialog),
              let count = confirm.activeGameCount?.int32Value, count > 0 else { return "pattern_delete_body" }
        return "pattern_delete_body_in_use \(count)"
    }

    /// Read-only: an alert closes only through its buttons, and each one sends its own event.
    private func showing(_ wanted: Kind) -> Binding<Bool> {
        Binding(get: { kind == wanted }, set: { _ in })
    }

    func body(content: Content) -> some View {
        content
            .alert(Text("pattern_same_shape_title \(sameShapeName)"), isPresented: showing(.sameShape)) {
                Button("action_save_anyway") { send(PatternEditorEventSaveAnyway.shared) }
                Button("action_keep_editing", role: .cancel) { send(PatternEditorEventKeepEditing.shared) }
            } message: {
                Text("pattern_same_shape_body")
            }
            .alert("pattern_leave_valid_title", isPresented: showing(.leaveSavable)) {
                Button("action_save") { send(PatternEditorEventSave.shared) }
                Button("action_discard", role: .destructive) { send(PatternEditorEventDiscard.shared) }
                Button("action_keep_editing", role: .cancel) { send(PatternEditorEventKeepEditing.shared) }
            } message: {
                Text("pattern_leave_valid_body")
            }
            .alert("pattern_leave_invalid_title", isPresented: showing(.leaveUnsavable)) {
                Button("action_discard", role: .destructive) { send(PatternEditorEventDiscard.shared) }
                Button("action_keep_editing", role: .cancel) { send(PatternEditorEventKeepEditing.shared) }
            } message: {
                Text("pattern_leave_invalid_body")
            }
            .alert("pattern_delete_title", isPresented: showing(.delete)) {
                Button("action_delete", role: .destructive) { send(PatternEditorEventConfirmDelete.shared) }
                Button("action_cancel", role: .cancel) { send(PatternEditorEventKeepEditing.shared) }
            } message: {
                Text(deleteBody)
            }
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

private func previewCells(_ selected: Set<Int>) -> [PatternCellUi] {
    (0..<25).map { (index: Int) -> PatternCellUi in
        let cellIndex = Int32(index)
        let row = Int32(index / 5 + 1)
        let column: Column = Column.companion.of(index: cellIndex)
        return PatternCellUi(index: cellIndex, column: column, row: row, isCenter: index == 12, isSelected: selected.contains(index))
    }
}

private let letterT: Set<Int> = [0, 1, 2, 3, 4, 7, 12, 17, 22]

private func previewState(
    isNew: Bool,
    selected: Set<Int>,
    name: String = "",
    nameProblem: PatternNameProblem? = nil,
    needsCell: Bool = false,
    dialog: PatternEditorDialog? = nil,
    error: PatternEditorError? = nil
) -> PatternEditorUiState {
    PatternEditorUiState(
        isNew: isNew,
        isLoading: false,
        cells: previewCells(selected),
        cellCount: Int32(selected.count),
        name: name,
        nameLength: Int32(name.count),
        maxNameLength: 30,
        nameProblem: nameProblem,
        needsCell: needsCell,
        dialog: dialog,
        error: error,
        isSaving: false,
        isLucky: false,
        canEditShape: true
    )
}

#Preview("Blank") {
    NavigationStack { PatternEditorContent(state: previewState(isNew: true, selected: []), send: { _ in }) }
}

#Preview("Editing") {
    NavigationStack { PatternEditorContent(state: previewState(isNew: false, selected: letterT, name: "Letter T"), send: { _ in }) }
}

#Preview("Errors") {
    NavigationStack {
        PatternEditorContent(
            state: previewState(isNew: true, selected: [12], name: "Blackout", nameProblem: .taken, needsCell: true, error: .saveFailed),
            send: { _ in }
        )
    }
}

#Preview("Delete") {
    NavigationStack {
        PatternEditorContent(
            state: previewState(isNew: false, selected: letterT, name: "Letter T", dialog: PatternEditorDialogConfirmDelete(activeGameCount: 2)),
            send: { _ in }
        )
    }
}
