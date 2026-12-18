import SwiftUI
import Shared

/// Shown as a full-screen cover from Game detail, so no swipe can skip the leave prompt (plan decision 6).
struct CardEditorView: View {
    @State private var model: CardEditorModel
    let onClose: () -> Void

    /// - Parameter cardId: the Card or Draft to edit, or nil for a new Card (spec 002 AC-3, AC-39).
    init(gameId: String, cardId: String?, onClose: @escaping () -> Void) {
        _model = State(initialValue: CardEditorModel(gameId: gameId, cardId: cardId))
        self.onClose = onClose
    }

    var body: some View {
        NavigationStack {
            CardEditorContent(state: model.state, labelResets: model.labelResets, send: model.send)
        }
        .task { await model.observeState() }
        .task { await model.observeEffects(onClose: onClose) }
    }
}

/// Stateless and previewable.
struct CardEditorContent: View {
    let state: CardEditorUiState
    var labelResets = 0
    let send: (CardEditorEvent) -> Void
    /// What the label field shows. It always ends up equal to `state.label`: a change the ViewModel
    /// refuses is replaced by the accepted label, so the field never shows text that won't be saved.
    @State private var labelText = ""
    /// The keypad hides while the label is being typed with the system keyboard (plan decision 3).
    @FocusState private var labelFocused: Bool

    private var isLoadFailed: Bool {
        if let error = state.error, case .loadFailed = onEnum(of: error) { return true }
        return false
    }

    private var isOpened: Bool { !state.isLoading && !isLoadFailed }

    var body: some View {
        content
            .navigationTitle(state.isNew ? LocalizedStringKey("editor_title_new") : LocalizedStringKey("editor_title_edit"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                // Every way out goes through Leave, which closes at once or asks first (AC-32, AC-34, AC-36).
                ToolbarItem(placement: .cancellationAction) {
                    Button("action_cancel") { send(CardEditorEventLeave.shared) }
                        .disabled(state.isSaving)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("action_save") { send(CardEditorEventSave.shared) }
                        .disabled(!isOpened || state.isSaving)
                }
            }
            .safeAreaInset(edge: .bottom) { keypad }
            .modifier(EditorDialogs(dialog: state.dialog, send: send))
    }

    @ViewBuilder
    private var content: some View {
        if state.isLoading {
            Color.clear
        } else if isLoadFailed {
            ContentUnavailableView("editor_error_load", systemImage: "exclamationmark.triangle")
        } else {
            // The keypad is a safe-area inset, so this height is what is left above it.
            GeometryReader { proxy in
                ScrollViewReader { scroller in
                    ScrollView {
                        editorBody(gridWidth: gridWidth(fitting: proxy.size))
                    }
                    // On a small screen part of the grid may scroll away: keep the Cell being typed in on screen.
                    .onChange(of: state.focusedIndex?.intValue) { _, focused in
                        guard let focused else { return }
                        withAnimation { scroller.scrollTo(focused) }
                    }
                }
            }
            .disabled(state.isSaving)
        }
    }

    /// The whole Card fits above the keypad, so the user never scrolls to reach the last row. The grid shrinks
    /// to the height left over, but a Cell never goes under 48pt: on a very small screen the content scrolls.
    private func gridWidth(fitting size: CGSize) -> CGFloat {
        let columns: CGFloat = 5
        let spacing: CGFloat = 4
        // Padding, the label with its counter, the column headers and the gaps around them (measured on iOS 26).
        let reserved: CGFloat = 160 + (hasTagLine ? 36 : 0)
        let cellByHeight = (size.height - reserved - spacing * (columns - 1)) / columns
        let cell = max(48, cellByHeight)
        return min(size.width - 32, cell * columns + spacing * (columns - 1))
    }

    private var hasTagLine: Bool { state.isLuckyNumbers || state.emptyCount > 0 }

    /// The live "Lucky numbers" tag and the count of empty Cells that Save stores as FREE (spec 008 AC-14).
    private var tagLine: some View {
        HStack(spacing: 8) {
            if state.isLuckyNumbers {
                BingleTag(text: "card_tag_lucky")
            }
            if state.emptyCount > 0 {
                Text("editor_empty_as_free \(state.emptyCount)")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
        }
    }

    private func editorBody(gridWidth: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            labelField
            if hasTagLine {
                tagLine
            }
            CardGridView(cells: state.cells, send: { event in
                labelFocused = false // leave the label, show the keypad
                send(event)
            })
            .frame(width: gridWidth)
            .frame(maxWidth: .infinity)
            flagReasons
            message
            if state.canDelete {
                Button("action_delete", role: .destructive) { send(CardEditorEventDelete.shared) }
                    .disabled(state.isSaving)
            }
        }
        .padding()
    }

    @ViewBuilder
    private var keypad: some View {
        if isOpened, !labelFocused, let mode = state.keypad, let focused = state.focusedIndex {
            CardKeypadView(mode: mode, focusedIndex: focused.int32Value, send: send)
                .disabled(state.isSaving)
        }
    }

    private var labelField: some View {
        VStack(alignment: .leading, spacing: 4) {
            TextField("editor_label_placeholder", text: $labelText)
                .textFieldStyle(.roundedBorder)
                .onChange(of: state.label, initial: true) { labelText = state.label }
                .onChange(of: labelText) { if labelText != state.label { send(CardEditorEventLabelChanged(label: labelText)) } }
                .onChange(of: labelResets) { labelText = state.label }
                .focused($labelFocused)
                .submitLabel(.done)
                .accessibilityLabel(Text("editor_label_label"))
            if isLabelTooLong {
                Text("editor_error_label_too_long \(state.maxLabelLength)")
                    .font(.footnote)
                    .foregroundStyle(BingleColors.error)
            } else {
                // The field stops at the limit, and the counter shows it (AC-15).
                Text("editor_label_counter \(state.labelLength) \(state.maxLabelLength)")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityLabel(Text("editor_label_counter_description \(state.labelLength) \(state.maxLabelLength)"))
            }
        }
    }

    private var isLabelTooLong: Bool {
        if let error = state.error, case .labelTooLong = onEnum(of: error) { return true }
        return false
    }

    /// The inline reason for each flagged Cell, in text, so the grid's markers never rely on color (AC-21, AC-22).
    @ViewBuilder
    private var flagReasons: some View {
        let flagged = state.cells.filter { !$0.flags.isEmpty }
        if !flagged.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                ForEach(Array(flagged.enumerated()), id: \.offset) { _, cell in
                    if cell.flags.contains(.outOfRange) {
                        Text("editor_reason_out_of_range \(cell.column.name) \(cell.row) \(cell.text) \(cell.rangeStart) \(cell.rangeEnd)")
                            .foregroundStyle(BingleColors.error)
                    }
                    if cell.flags.contains(.duplicate) {
                        Text("editor_reason_duplicate \(cell.column.name) \(cell.row) \(cell.text)")
                            .foregroundStyle(BingleColors.error)
                    }
                }
            }
            .font(.subheadline)
        }
    }

    @ViewBuilder
    private var message: some View {
        if let error = state.error {
            switch onEnum(of: error) {
            case .needsANumber:
                Text("editor_error_needs_number").foregroundStyle(BingleColors.error)
            case .flaggedCells:
                Text("editor_error_flagged").foregroundStyle(BingleColors.error)
            case .saveFailed:
                Text("editor_error_save").foregroundStyle(BingleColors.error)
            case .deleteFailed:
                Text("editor_error_delete").foregroundStyle(BingleColors.error)
            case .labelTooLong, .loadFailed:
                // Shown by the label field, and in place of the editor.
                EmptyView()
            }
        }
    }
}

/// The leave prompts, the duplicate-Card warning and the delete confirmation. Each has a cancel
/// button that sends "Keep editing".
private struct EditorDialogs: ViewModifier {
    let dialog: EditorDialog?
    let send: (CardEditorEvent) -> Void

    private enum Kind { case leaveInvalid, leaveValid, duplicate, delete }

    private var kind: Kind? {
        guard let dialog else { return nil }
        switch onEnum(of: dialog) {
        case .leaveInvalid: return .leaveInvalid
        case .leaveValid: return .leaveValid
        case .duplicateCard: return .duplicate
        case .confirmDelete: return .delete
        // Spec 014: only the lucky Card editor asks for a Pattern name; its screen arrives in PR 4.
        case .nameLuckyPattern: return nil
        }
    }

    /// Read-only: an alert closes only through its buttons, and each one sends its own event.
    private func showing(_ wanted: Kind) -> Binding<Bool> {
        Binding(get: { kind == wanted }, set: { _ in })
    }

    func body(content: Content) -> some View {
        content
            .alert("editor_leave_invalid_title", isPresented: showing(.leaveInvalid)) {
                Button("action_save_as_draft") { send(CardEditorEventSaveAsDraft.shared) }
                Button("action_discard", role: .destructive) { send(CardEditorEventDiscard.shared) }
                Button("action_keep_editing", role: .cancel) { send(CardEditorEventKeepEditing.shared) }
            } message: {
                Text("editor_leave_invalid_body")
            }
            .alert("editor_leave_valid_title", isPresented: showing(.leaveValid)) {
                Button("action_save") { send(CardEditorEventSave.shared) }
                Button("action_discard", role: .destructive) { send(CardEditorEventDiscard.shared) }
                Button("action_keep_editing", role: .cancel) { send(CardEditorEventKeepEditing.shared) }
            } message: {
                Text("editor_leave_valid_body")
            }
            .alert("editor_duplicate_title", isPresented: showing(.duplicate)) {
                Button("action_save_anyway") { send(CardEditorEventSaveAnyway.shared) }
                Button("action_keep_editing", role: .cancel) { send(CardEditorEventKeepEditing.shared) }
            } message: {
                Text("editor_duplicate_body")
            }
            .alert("editor_delete_title", isPresented: showing(.delete)) {
                Button("action_delete", role: .destructive) { send(CardEditorEventConfirmDelete.shared) }
                Button("action_cancel", role: .cancel) { send(CardEditorEventKeepEditing.shared) }
            } message: {
                Text("editor_delete_body")
            }
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

private func previewCell(_ index: Int, _ token: Any?, flags: Set<CellFlag> = [], focused: Int? = 0) -> CellUi {
    let column = Column.companion.of(index: Int32(index))
    return CellUi(
        column: column,
        row: Int32(index / 5 + 1),
        rangeStart: column.range.first,
        rangeEnd: column.range.last,
        text: (token as? Int).map(String.init) ?? "",
        isFree: (token as? String) == "F",
        isEmpty: token == nil,
        flags: flags,
        isFocused: index == focused,
        isInRoute: false
    )
}

private func previewState(cells: [CellUi], isNew: Bool = true, focused: Int32? = 0, keypad: KeypadMode? = .number,
                          lucky: Bool = false, empty: Int32 = 0, dialog: EditorDialog? = nil, error: EditorError? = nil) -> CardEditorUiState {
    CardEditorUiState(
        isNew: isNew,
        isLoading: false,
        cells: cells,
        focusedIndex: focused.map { KotlinInt(value: $0) },
        keypad: keypad,
        label: isNew ? "" : "Blue 0042",
        labelLength: isNew ? 0 : 9,
        maxLabelLength: 20,
        isLuckyNumbers: lucky,
        luckyPatterns: [],
        chosenPatternId: nil,
        luckyShape: [],
        luckyShapeName: nil,
        emptyCount: empty,
        dialog: dialog,
        error: error,
        isSaving: false
    )
}

private let blankCells = (0..<25).map { previewCell($0, $0 == 12 ? "F" : nil) }

private let flaggedCells: [CellUi] = {
    let tokens: [Any?] = [
        14, 16, 31, 46, 61,
        22, 17, 32, 47, 62,
        11, 18, "F", 48, 63,
        1, 19, 33, 49, nil,
        11, nil, 34, 50, nil,
    ]
    return tokens.enumerated().map { index, token in
        let flags: Set<CellFlag> = switch index {
        case 5: [.outOfRange]
        case 10, 20: [.duplicate]
        default: []
        }
        return previewCell(index, token, flags: flags, focused: 21)
    }
}()

#Preview("Blank") {
    NavigationStack { CardEditorContent(state: previewState(cells: blankCells), send: { _ in }) }
}

#Preview("Flagged") {
    NavigationStack {
        CardEditorContent(
            state: previewState(cells: flaggedCells, isNew: false, focused: 21, lucky: true, empty: 3, error: EditorErrorFlaggedCells.shared),
            send: { _ in }
        )
    }
}

#Preview("Lucky numbers") {
    let tokens: [Any?] = ["F", 16, 31, "F", 61, 3, "F", 32, 47, "F", 11, 18, 40, 48, 63, "F", 19, 33, "F", 64, 7, "F", 34, 50, "F"]
    return NavigationStack {
        CardEditorContent(
            state: previewState(cells: tokens.enumerated().map { previewCell($0, $1) }, keypad: .free, lucky: true),
            send: { _ in }
        )
    }
}

#Preview("Leave prompt") {
    NavigationStack { CardEditorContent(state: previewState(cells: blankCells, dialog: EditorDialogLeaveInvalid.shared), send: { _ in }) }
}

#Preview("Leave with a valid card") {
    NavigationStack { CardEditorContent(state: previewState(cells: blankCells, dialog: EditorDialogLeaveValid.shared), send: { _ in }) }
}

#Preview("Duplicate card") {
    NavigationStack {
        CardEditorContent(state: previewState(cells: flaggedCells, isNew: false, dialog: EditorDialogDuplicateCard.shared), send: { _ in })
    }
}

#Preview("Couldn't open") {
    NavigationStack {
        CardEditorContent(state: previewState(cells: [], isNew: false, focused: nil, keypad: nil, error: EditorErrorLoadFailed.shared), send: { _ in })
    }
}

#Preview("Delete") {
    NavigationStack {
        CardEditorContent(state: previewState(cells: flaggedCells, isNew: false, dialog: EditorDialogConfirmDelete.shared), send: { _ in })
    }
}
