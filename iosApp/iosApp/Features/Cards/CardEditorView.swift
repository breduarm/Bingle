import SwiftUI
import Shared

/// Shown as a full-screen cover from Game detail, so no swipe can skip the leave prompt (plan decision 6).
struct CardEditorView: View {
    @State private var model: CardEditorModel
    /// In an import's review, the part of its page the Card was read from (spec 006 AC-25a), to compare with.
    private var region: UIImage?
    let onClose: () -> Void

    /// - Parameter cardId: the Card or Draft to edit, or nil for a new Card (spec 002 AC-3, AC-39).
    /// - Parameter lucky: a new lucky Card (spec 014 AC-6). An edited Card keeps its kind.
    init(gameId: String, cardId: String?, lucky: Bool = false, onClose: @escaping () -> Void) {
        _model = State(initialValue: CardEditorModel(gameId: gameId, cardId: cardId, lucky: lucky))
        self.onClose = onClose
    }

    /// A Card of an import, from its review (spec 006 AC-28). The model is made by the review, once per opening.
    init(model: CardEditorModel, region: UIImage?, onClose: @escaping () -> Void) {
        _model = State(initialValue: model)
        self.region = region
        self.onClose = onClose
    }

    var body: some View {
        NavigationStack {
            CardEditorContent(state: model.state, labelResets: model.labelResets, region: region, send: model.send)
        }
        .task { await model.observeState() }
        .task { await model.observeEffects(onClose: onClose) }
    }
}

/// Stateless and previewable.
struct CardEditorContent: View {
    let state: CardEditorUiState
    var labelResets = 0
    var region: UIImage?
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
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                // Every way out goes through Leave, which closes at once or asks first (AC-32, AC-34, AC-36).
                ToolbarItem(placement: .cancellationAction) {
                    Button("action_cancel") { send(CardEditorEventLeave.shared) }
                        .disabled(state.isSaving)
                }
                // In an import, "Done" keeps the changes in the review; nothing is saved yet (spec 006 AC-28).
                ToolbarItem(placement: .confirmationAction) {
                    Button(state.isImport ? "action_done" : "action_save") { send(CardEditorEventSave.shared) }
                        .disabled(!isOpened || state.isSaving)
                }
            }
            .safeAreaInset(edge: .bottom) { keypad }
            .modifier(EditorDialogs(dialog: state.dialog, send: send))
            .modifier(NameLuckyPatternPrompt(dialog: state.dialog, isSaving: state.isSaving, send: send))
    }

    /// The kind is in the title (spec 014 AC-6, AC-8).
    private var title: LocalizedStringKey {
        if state.isImport { return "import_editor_title" }
        return switch (state.isLuckyNumbers, state.isNew) {
        case (true, true): "editor_title_new_lucky"
        case (true, false): "editor_title_edit_lucky"
        case (false, true): "editor_title_new"
        case (false, false): "editor_title_edit"
        }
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
        // A lucky Card also has its Pattern choice above the grid.
        let reserved: CGFloat = 160 + (hasTagLine ? 36 : 0) + (state.isLuckyNumbers ? 64 : 0) + (region == nil ? 0 : Self.regionHeight + 16)
        let cellByHeight = (size.height - reserved - spacing * (columns - 1)) / columns
        let cell = max(48, cellByHeight)
        return min(size.width - 32, cell * columns + spacing * (columns - 1))
    }

    /// The printed region's height: room is kept for the Card.
    private static let regionHeight: CGFloat = 200

    /// A lucky Card leaves most Cells empty on purpose: its shape preview says what is saved instead. Missing Cells
    /// (spec 006 AC-29) are said on any Card.
    private var hasTagLine: Bool { (!state.isLuckyNumbers && state.emptyCount > 0) || state.missingCount > 0 }

    /// The count of empty Cells that Save stores as FREE (spec 008 AC-14), and of Missing Cells that it never does
    /// (spec 006 AC-29). The kind is in the title (spec 014 AC-6, AC-8).
    private var tagLine: some View {
        VStack(alignment: .leading, spacing: 8) {
            if state.missingCount > 0 {
                Text("editor_missing_cells \(state.missingCount)")
                    .font(.footnote)
                    .foregroundStyle(BingleColors.error)
                    .lineLimit(2)
            }
            if !state.isLuckyNumbers && state.emptyCount > 0 {
                // An import keeps empty Cells as Missing, so the Card stays incomplete (spec 006 AC-29).
                Text(state.isImport ? "import_editor_empty_kept_missing \(state.emptyCount)" : "editor_empty_as_free \(state.emptyCount)")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
        }
    }

    private func editorBody(gridWidth: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            if let region {
                // Shown, not read: the grid says the same numbers (spec 006 AC-25a).
                Image(uiImage: region)
                    .resizable()
                    .scaledToFit()
                    .frame(maxWidth: .infinity, maxHeight: Self.regionHeight)
                    .accessibilityHidden(true)
            }
            labelField
            if hasTagLine {
                tagLine
            }
            if state.isLuckyNumbers {
                LuckyPatternChoice(state: state, send: send)
            }
            CardGridView(cells: state.cells, send: { event in
                labelFocused = false // leave the label, show the keypad
                send(event)
            })
            .frame(width: gridWidth)
            .frame(maxWidth: .infinity)
            if state.isLuckyNumbers {
                LuckyShapePreview(state: state)
            }
            flagReasons
            message
            if state.canDelete {
                Button(state.isImport ? "import_remove" : "action_delete", role: .destructive) { send(CardEditorEventDelete.shared) }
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
        let flagged = state.cells.filter { !$0.flags.isEmpty || $0.readFlag == .check || $0.readFlag == .unreadable }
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
                    // What reading found, until the Cell is changed (spec 006 AC-28).
                    if cell.readFlag == .check {
                        Text("import_reason_check \(cell.column.name) \(cell.row) \(cell.text)")
                            .foregroundStyle(BingleColors.error)
                    } else if cell.readFlag == .unreadable {
                        Text("import_reason_unreadable \(cell.column.name) \(cell.row)")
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
            case .missingCells:
                Text("editor_error_missing").foregroundStyle(BingleColors.error)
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

    private enum Kind { case leaveInvalid, leaveValid, leaveImport, duplicate, delete }

    private var kind: Kind? {
        guard let dialog else { return nil }
        switch onEnum(of: dialog) {
        case .leaveInvalid: return .leaveInvalid
        case .leaveValid: return .leaveValid
        case .leaveImport: return .leaveImport
        case .duplicateCard: return .duplicate
        case .confirmDelete: return .delete
        // Spec 014 AC-12: a sheet of its own, `NameLuckyPatternPrompt`.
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
            // Spec 006 AC-28: an import's Card; "Keep changes" writes them into the import.
            .alert("editor_leave_import_title", isPresented: showing(.leaveImport)) {
                Button("action_keep_changes") { send(CardEditorEventSave.shared) }
                Button("action_discard_changes", role: .destructive) { send(CardEditorEventDiscard.shared) }
                Button("action_keep_editing", role: .cancel) { send(CardEditorEventKeepEditing.shared) }
            } message: {
                Text("editor_leave_import_body")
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

private func previewCell(_ index: Int, _ token: Any?, flags: Set<CellFlag> = [], focused: Int? = 0, inRoute: Bool = false) -> CellUi {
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
        isInRoute: inRoute,
        isMissing: (token as? String) == "?",
        readFlag: nil
    )
}

private func previewState(cells: [CellUi], isNew: Bool = true, focused: Int32? = 0, keypad: KeypadMode? = .number,
                          lucky: Bool = false, empty: Int32 = 0, dialog: EditorDialog? = nil, error: EditorError? = nil,
                          chosen: String? = nil, shape: Set<Int> = []) -> CardEditorUiState {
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
        luckyPatterns: lucky ? previewLuckyPatterns : [],
        chosenPatternId: chosen,
        luckyShape: Set(shape.map { KotlinInt(int: Int32($0)) }),
        luckyShapeName: nil,
        emptyCount: empty,
        missingCount: 0,
        dialog: dialog,
        error: error,
        isImport: false,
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
            state: previewState(cells: flaggedCells, isNew: false, focused: 21, empty: 3, error: EditorErrorFlaggedCells.shared),
            send: { _ in }
        )
    }
}

private let previewLuckyPatterns = [
    LuckyPatternUi(id: "lucky_plus", name: "+", shape: Set([2, 7, 10, 11, 13, 14, 17, 22].map { KotlinInt(int: $0) }), isBuiltIn: true),
    LuckyPatternUi(id: "pair", name: "Diagonal ends", shape: Set([0, 24].map { KotlinInt(int: $0) }), isBuiltIn: false),
]

/// Spec 014 AC-6: a lucky Card starts with every Cell empty, and no Pattern chosen.
#Preview("Lucky blank") {
    NavigationStack {
        CardEditorContent(state: previewState(cells: (0..<25).map { previewCell($0, nil) }, lucky: true), send: { _ in })
    }
}

/// Spec 014 AC-7b: "+" chosen, its Cells marked, half typed, focus on its next Cell.
#Preview("Lucky, pattern chosen") {
    let route: Set<Int> = [2, 7, 10, 11, 13, 14, 17, 22]
    let tokens: [Int: Int] = [2: 31, 7: 32, 10: 5, 11: 20]
    return NavigationStack {
        CardEditorContent(
            state: previewState(
                cells: (0..<25).map { previewCell($0, tokens[$0], focused: 17, inRoute: route.contains($0)) },
                focused: 17,
                lucky: true,
                chosen: "lucky_plus",
                shape: [2, 7, 10, 11]
            ),
            send: { _ in }
        )
    }
}

/// Spec 014 AC-12: a new shape asks for its Pattern's name before the Card is saved.
#Preview("Lucky, name the pattern") {
    let tokens: [Int: Int] = [0: 11, 24: 75]
    return NavigationStack {
        CardEditorContent(
            state: previewState(
                cells: (0..<25).map { previewCell($0, tokens[$0], focused: nil) },
                focused: nil,
                lucky: true,
                dialog: EditorDialogNameLuckyPattern(name: "", problem: nil),
                shape: [0, 24]
            ),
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
